package com.gumygam.arcabba.ui

import com.gumygam.arcabba.core.console.Action as ConsoleAction
import com.gumygam.arcabba.core.console.ConsoleGame
import com.gumygam.arcabba.core.console.ConsoleGames
import com.gumygam.arcabba.ui.console.ConsoleClear
import com.gumygam.arcabba.ui.console.ConsoleHomeScreen
import com.gumygam.arcabba.ui.console.ConsoleLevelsScreen
import com.gumygam.arcabba.ui.console.ConsolePlayScreen
import com.gumygam.arcabba.ui.console.PlayActions
import com.gumygam.arcabba.ui.console.PlayState
import com.gumygam.arcabba.ui.i18n.LocalStrings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gumygam.arcabba.core.Progress
import com.gumygam.arcabba.core.Progression
import com.gumygam.arcabba.core.Puzzle
import com.gumygam.arcabba.core.Session
import com.gumygam.arcabba.core.SubmitResult
import com.gumygam.arcabba.feedback.Cue
import com.gumygam.arcabba.ui.screens.Finish
import com.gumygam.arcabba.ui.screens.HomeScreen
import com.gumygam.arcabba.ui.screens.HomeState
import com.gumygam.arcabba.ui.screens.PuzzleActions
import com.gumygam.arcabba.ui.screens.PuzzleScreen
import com.gumygam.arcabba.ui.screens.SettingsScreen
import com.gumygam.arcabba.ui.screens.WorldScreen
import com.gumygam.arcabba.ui.screens.WorldState
import kotlinx.coroutines.launch

private fun NavHostController.play(p: Puzzle, daily: Boolean = false) =
    navigate("play/${p.worldId}/${p.index}?daily=$daily")

@Composable
fun AppNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val progress by vm.progress.collectAsStateWithLifecycle()

    NavHost(nav, startDestination = "home") {
        composable("home") {
            val s = LocalStrings.current
            val today = vm.today()
            val daily = vm.dailyPuzzle(today)
            val cont = vm.continuePuzzle(progress)
            val worlds = vm.worldStatuses(progress)
            HomeScreen(
                state = HomeState(
                    totalSolved = progress.totalSolved,
                    totalPuzzles = worlds.sumOf { it.info.count },
                    totalStars = progress.totalStars,
                    streak = progress.liveStreak(today),
                    bestStreak = progress.bestStreak,
                    dailyLabel = s.dailyDate(today),
                    dailyPreview = daily.train.first().input,
                    dailyDone = vm.dailyDone(progress),
                    continueLabel = cont?.let { p -> s.puzzleLabel(worlds.indexOfFirst { it.info.id == p.worldId } + 1, p.index + 1) },
                    worlds = worlds,
                    consoleStars = progress.console.values.sumOf { it.stars },
                    consoleMaxStars = ConsoleGames.size * 12 * 3,
                ),
                onDaily = { nav.play(daily, daily = true) },
                onContinue = { cont?.let { nav.play(it) } },
                onWorld = { nav.navigate("world/$it") },
                onSettings = { nav.navigate("settings") },
                onConsole = { nav.navigate("console") },
            )
        }
        composable("console") {
            ConsoleHomeScreen(ConsoleGames, { vm.consoleRecords(it, progress) }, { nav.navigate("console/$it") }, { nav.popBackStack() })
        }
        composable("console/{game}", arguments = listOf(navArgument("game") { type = NavType.StringType })) { entry ->
            val game = ConsoleGames.first { it.id == entry.arguments!!.getString("game") }
            ConsoleLevelsScreen(game, vm.consoleRecords(game.id, progress), { nav.navigate("console/${game.id}/$it") }, { nav.popBackStack() })
        }
        composable(
            "console/{game}/{level}",
            arguments = listOf(navArgument("game") { type = NavType.StringType }, navArgument("level") { type = NavType.IntType }),
        ) { entry ->
            val game = ConsoleGames.first { it.id == entry.arguments!!.getString("game") }
            ConsolePlayRoute(vm, nav, game, entry.arguments!!.getInt("level"))
        }
        composable("world/{wid}", arguments = listOf(navArgument("wid") { type = NavType.StringType })) { entry ->
            val wid = entry.arguments!!.getString("wid")!!
            val info = vm.repo.worlds.first { it.id == wid }
            WorldScreen(
                state = WorldState(info.id, info.title, info.subtitle, vm.repo.puzzles(wid).map { progress.record(it.id) }),
                onBack = { nav.popBackStack() },
                onPuzzle = { i -> nav.play(vm.repo.puzzle(wid, i)) },
            )
        }
        composable(
            "play/{wid}/{idx}?daily={daily}",
            arguments = listOf(
                navArgument("wid") { type = NavType.StringType },
                navArgument("idx") { type = NavType.IntType },
                navArgument("daily") { type = NavType.BoolType; defaultValue = false },
            ),
        ) { entry ->
            val a = entry.arguments!!
            val puzzle = vm.repo.puzzle(a.getString("wid")!!, a.getInt("idx"))
            PuzzleRoute(vm, nav, puzzle, a.getBoolean("daily"))
        }
        composable("settings") { SettingsRoute(vm, nav) }
    }
}

@Composable
private fun PuzzleRoute(vm: AppViewModel, nav: NavHostController, puzzle: Puzzle, isDaily: Boolean) {
    val s = LocalStrings.current
    val view = LocalView.current
    val worldPos = vm.repo.worlds.indexOfFirst { it.id == puzzle.worldId } + 1
    var round by remember { mutableIntStateOf(0) }
    // Read once per puzzle: toggling the setting mid-puzzle never wipes work in progress.
    val sizedToAnswer = remember(puzzle.id, round) { vm.settings.value.answerSized }
    var session by remember(puzzle.id, round) { mutableStateOf(Session.start(puzzle, sizedToAnswer)) }
    var lastResult by remember(puzzle.id, round) { mutableStateOf<SubmitResult?>(null) }
    var tick by remember(puzzle.id, round) { mutableIntStateOf(0) }
    var finish by remember(puzzle.id, round) { mutableStateOf<Finish?>(null) }
    var lastPaint by remember { mutableStateOf(0L) }

    fun goNext() {
        val flags = vm.solvedFlags(puzzle.worldId)
        val nextIdx = (puzzle.index + 1 until flags.size).firstOrNull { !flags[it] && Progression.unlocked(flags, it) }
            ?: flags.indices.firstOrNull { !flags[it] && Progression.unlocked(flags, it) }
        val next = if (isDaily) vm.continuePuzzle() else nextIdx?.let { vm.repo.puzzle(puzzle.worldId, it) }
        nav.popBackStack()
        if (next != null) nav.play(next)
    }

    PuzzleScreen(
        title = if (isDaily) s.dailyPuzzle.lowercase(s.locale).replaceFirstChar { it.titlecase(s.locale) } else s.puzzleLabel(worldPos, puzzle.index + 1),
        session = session,
        lastResult = lastResult,
        resultTick = tick,
        finish = finish,
        actions = PuzzleActions(
            onBack = { nav.popBackStack() },
            update = { f -> session = f(session) },
            onSubmit = {
                val (next, result) = session.submit()
                session = next
                lastResult = result
                tick++
                vm.feedback.play(
                    when (result) {
                        SubmitResult.Correct -> if (next.finished) Cue.SOLVED else Cue.CORRECT
                        else -> Cue.WRONG
                    },
                    view,
                )
                if (next.finished) {
                    val out = vm.finish(next, isDaily)
                    finish = Finish(next.allSolved, out.stars, out.newlyUnlockedWorld?.let { s.worldSubtitle(it.id, it.subtitle) }, out.dailyStreak)
                    if (out.newlyUnlockedWorld != null) vm.feedback.play(Cue.UNLOCK, view)
                }
            },
            onNext = { goNext() },
            onRetry = { round++ },
            onStroke = {
                // Throttle paint ticks so long strokes don't turn into a buzz.
                val now = System.currentTimeMillis()
                if (now - lastPaint > 45) { vm.feedback.play(Cue.PAINT, view); lastPaint = now }
            },
        ),
    )
}

@Composable
private fun SettingsRoute(vm: AppViewModel, nav: NavHostController) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var pendingImport by remember { mutableStateOf<Progress?>(null) }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: ""
    }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val r = vm.exportTo(uri)
            Toast.makeText(ctx, if (r.isSuccess) s.exported else s.exportFailed, Toast.LENGTH_SHORT).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            vm.readImport(uri)
                .onSuccess { pendingImport = it }
                .onFailure { Toast.makeText(ctx, s.notProgressFile, Toast.LENGTH_LONG).show() }
        }
    }

    SettingsScreen(
        settings = settings,
        version = version,
        onBack = { nav.popBackStack() },
        onChange = vm::updateSettings,
        onExport = { exporter.launch("arc-abba-progress.json") },
        onImport = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
    )

    pendingImport?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(s.replaceTitle) },
            text = {
                Text(
                    s.replaceBody(vm.progress.value.totalSolved, p.totalSolved),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.applyImport(p); pendingImport = null
                    Toast.makeText(ctx, s.imported, Toast.LENGTH_SHORT).show()
                }) { Text(s.replaceConfirm) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(s.keepCurrent) } },
        )
    }
}

@Composable
private fun ConsolePlayRoute(vm: AppViewModel, nav: NavHostController, game: ConsoleGame, level: Int) {
    val view = LocalView.current
    val progress by vm.progress.collectAsStateWithLifecycle()
    var round by remember { mutableIntStateOf(0) }
    var state by remember(game.id, level, round) { mutableStateOf(game.start(level)) }
    var moves by remember(game.id, level, round) { mutableIntStateOf(0) }
    var cleared by remember(game.id, level, round) { mutableStateOf<ConsoleClear?>(null) }
    val par = game.levels[level].par

    fun act(a: ConsoleAction) {
        if (cleared != null) return
        val step = state.apply(a) ?: return
        state = step.state
        if (step.counted) moves++
        if (state.won) {
            val stars = vm.finishConsole(game.id, level, moves, par)
            cleared = ConsoleClear(stars, moves, par, hasNext = level + 1 < game.levels.size)
            vm.feedback.play(Cue.SOLVED, view)
        } else {
            vm.feedback.play(if (step.counted) Cue.PAINT else Cue.TAP, view)
        }
    }

    ConsolePlayScreen(
        PlayState(game.id, level, state.screen(), moves, par, progress.consoleRecord(game.id, level)?.bestMoves, cleared),
        PlayActions(
            onDir = { act(ConsoleAction.Move(it)) },
            onA = { act(ConsoleAction.A) },
            onTap = { r, c -> act(ConsoleAction.Tap(r, c)) },
            onRestart = { round++ },
            onNext = { nav.popBackStack(); nav.navigate("console/${game.id}/${level + 1}") },
            onBack = { nav.popBackStack() },
        ),
    )
}
