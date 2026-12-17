package com.gumygam.arcabba.ui

import com.gumygam.arcabba.ui.screens.StatsState
import com.gumygam.arcabba.ui.screens.StatsScreen
import com.gumygam.arcabba.ui.screens.DailyView
import com.gumygam.arcabba.ui.screens.HintKind
import com.gumygam.arcabba.ui.rewards.RewardsState
import com.gumygam.arcabba.ui.rewards.RewardsScreen
import com.gumygam.arcabba.ui.rewards.MissionView
import com.gumygam.arcabba.ui.rewards.AchievementView
import com.gumygam.arcabba.ui.i18n.rewardLines
import com.gumygam.arcabba.core.SpinResult
import com.gumygam.arcabba.core.Rewards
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
import com.gumygam.arcabba.ui.screens.WorldStat
import com.gumygam.arcabba.ui.screens.WorldState
import kotlinx.coroutines.launch

/** [tier]: 0-2 for one of today's daily puzzles, -1 otherwise. */
private fun NavHostController.play(p: Puzzle, tier: Int = -1) =
    navigate("play/${p.worldId}/${p.index}?daily=$tier")

private fun shareText(ctx: android.content.Context, text: String) {
    // Plain text through the system share sheet: no permission, nothing leaves the phone unless the player sends it.
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
    runCatching { ctx.startActivity(android.content.Intent.createChooser(send, null)) }
}

private const val REPO_URL = "https://github.com/GumyGam/arc-abba"

@Composable
fun AppNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val progress by vm.progress.collectAsStateWithLifecycle()

    NavHost(nav, startDestination = "home") {
        composable("home") {
            val s = LocalStrings.current
            val today = vm.today()
            val dailies = (0..2).map { vm.dailyPuzzle(it, today) }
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
                    dailies = dailies.mapIndexed { t, p -> DailyView(p.train.first().input, progress.dailyDone(today, t)) },
                    continueLabel = cont?.let { p -> s.puzzleLabel(worlds.indexOfFirst { it.info.id == p.worldId }, p.index + 1) },
                    worlds = worlds,
                    consoleStars = progress.console.values.sumOf { it.stars },
                    consoleMaxStars = ConsoleGames.size * 12 * 3,
                    coins = progress.rewards.coins,
                    level = Rewards.level(progress.rewards.xp),
                    xpInLevel = progress.rewards.xp - Rewards.xpForLevel(Rewards.level(progress.rewards.xp)),
                    xpForNext = Rewards.xpForLevel(Rewards.level(progress.rewards.xp) + 1) - Rewards.xpForLevel(Rewards.level(progress.rewards.xp)),
                    missionsDone = Rewards.missionProgress(progress.rewards, today).count { (m, v) -> v >= m.target },
                    spinReady = Rewards.canSpin(progress.rewards, today),
                    chests = progress.rewards.chests,
                    freezes = progress.freezes,
                    showMeta = progress.totalSolved + progress.console.size + progress.sudokuSolved >= 10,
                    sudokuSolved = progress.sudoku.size,
                    sudokuTotal = com.gumygam.arcabba.core.sudoku.SudokuPacks.PLAN.sumOf { it.second },
                    sudokuDailyDone = today.toEpochDay() in progress.sudokuDaily,
                ),
                onDaily = { t -> nav.play(dailies[t], t) },
                onContinue = { cont?.let { nav.play(it) } },
                onWorld = { nav.navigate("world/$it") },
                onSettings = { nav.navigate("settings") },
                onConsole = { nav.navigate("console") },
                onSudoku = { nav.navigate("sudoku") },
                onArcade = { nav.navigate("arcade") },
                onPoke = { vm.unlockSecret("abba_poke") != null },
                onRewards = { nav.navigate("rewards") },
                onStats = { nav.navigate("stats") },
            )
        }
        composable("stats") { StatsRoute(vm, nav) }
        composable("arcade") { com.gumygam.arcabba.ui.arcade.ArcadeHubRoute(vm, nav) }
        composable("collection") { com.gumygam.arcabba.ui.arcade.CollectionRoute(vm, nav) }
        composable("dive") { com.gumygam.arcabba.ui.arcade.DiveHubRoute(vm, nav) }
        composable("dive/play") { com.gumygam.arcabba.ui.arcade.DivePlayRoute(vm, nav) }
        composable("runner") { com.gumygam.arcabba.ui.arcade.RunnerSelectRoute(vm, nav) }
        composable("runner/{level}", arguments = listOf(navArgument("level") { type = NavType.IntType })) { entry ->
            val i = entry.arguments!!.getInt("level")
            if (i in 0 until com.gumygam.arcabba.core.arcade.RunnerLevels.COUNT) com.gumygam.arcabba.ui.arcade.RunnerPlayRoute(vm, nav, i)
        }
        composable("backgammon") { com.gumygam.arcabba.ui.arcade.BackgammonMenuRoute(vm, nav) }
        composable("backgammon/{mode}", arguments = listOf(navArgument("mode") { type = NavType.StringType })) { entry ->
            val mode = entry.arguments!!.getString("mode")!!
            if (mode in setOf("easy", "medium", "hard", "friend")) com.gumygam.arcabba.ui.arcade.BackgammonPlayRoute(vm, nav, mode)
        }
        composable("sudoku") { com.gumygam.arcabba.ui.sudoku.SudokuHubRoute(vm, nav) }
        composable("sudoku/pack/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
            val id = entry.arguments!!.getString("id")!!
            if (id in com.gumygam.arcabba.core.sudoku.SudokuPacks.ids()) com.gumygam.arcabba.ui.sudoku.SudokuPackRoute(vm, nav, id)
        }
        composable("sudoku/play/{key}", arguments = listOf(navArgument("key") { type = NavType.StringType })) { entry ->
            com.gumygam.arcabba.ui.sudoku.SudokuPlayRoute(vm, nav, entry.arguments!!.getString("key")!!)
        }
        composable("rewards") { RewardsRoute(vm, nav) }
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
                navArgument("daily") { type = NavType.IntType; defaultValue = -1 },
            ),
        ) { entry ->
            val a = entry.arguments!!
            val puzzle = vm.repo.puzzle(a.getString("wid")!!, a.getInt("idx"))
            PuzzleRoute(vm, nav, puzzle, a.getInt("daily").takeIf { it in 0..2 })
        }
        composable("settings") { SettingsRoute(vm, nav) }
    }
}

@Composable
private fun PuzzleRoute(vm: AppViewModel, nav: NavHostController, puzzle: Puzzle, dailyTier: Int?) {
    val ctx = LocalContext.current
    val s = LocalStrings.current
    val view = LocalView.current
    val worldPos = vm.repo.worlds.indexOfFirst { it.id == puzzle.worldId }
    var round by remember { mutableIntStateOf(0) }
    // Read once per puzzle: toggling the setting mid-puzzle never wipes work in progress.
    val sizedToAnswer = remember(puzzle.id, round) { vm.settings.value.answerSized }
    var session by remember(puzzle.id, round) { mutableStateOf(Session.start(puzzle, sizedToAnswer)) }
    var lastResult by remember(puzzle.id, round) { mutableStateOf<SubmitResult?>(null) }
    var tick by remember(puzzle.id, round) { mutableIntStateOf(0) }
    var finish by remember(puzzle.id, round) { mutableStateOf<Finish?>(null) }
    var lastPaint by remember { mutableStateOf(0L) }
    val progress by vm.progress.collectAsStateWithLifecycle()

    fun goNext() {
        val flags = vm.solvedFlags(puzzle.worldId)
        val nextIdx = (puzzle.index + 1 until flags.size).firstOrNull { !flags[it] && Progression.unlocked(flags, it) }
            ?: flags.indices.firstOrNull { !flags[it] && Progression.unlocked(flags, it) }
        val next = if (dailyTier != null) vm.continuePuzzle() else nextIdx?.let { vm.repo.puzzle(puzzle.worldId, it) }
        nav.popBackStack()
        if (next != null) nav.play(next)
    }

    PuzzleScreen(
        title = if (dailyTier != null) s.dailyTitle(dailyTier) else s.puzzleLabel(worldPos, puzzle.index + 1),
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
                    val out = vm.finish(next, dailyTier)
                    val share = if (dailyTier != null && next.allSolved) buildString {
                        append("ARC-Abba · ").append(s.dailyTitle(dailyTier)).append(" · ").append(vm.today()).append('\n')
                        append("⭐".repeat(out.stars)).append('\n')
                        // one row per test: a red square for each wrong try, then a green one. No colours of the answer.
                        next.attempts.forEach { a -> append("🟥".repeat(a.triesUsed - 1)).append("🟩").append('\n') }
                        append("🔥 ").append(s.shareStreak(vm.progress.value.liveStreak(vm.today()))).append('\n').append(REPO_URL)
                    } else null
                    finish = Finish(next.allSolved, out.stars, out.newlyUnlockedWorld?.let { s.worldSubtitle(it.id, it.subtitle) }, out.dailyStreak,
                        out.rewards.coins, s.rewardLines(out.rewards), share)
                    if (out.newlyUnlockedWorld != null) vm.feedback.play(Cue.UNLOCK, view)
                }
            },
            onNext = { goNext() },
            onRetry = { round++ },
            onStroke = {
                // Throttle paint ticks so long strokes don't turn into a buzz.
                val now = System.currentTimeMillis()
                if (now - lastPaint > 45) { vm.feedback.note(session.colour, view); lastPaint = now }
            },
            onShare = { shareText(ctx, it) },
            onHint = { kind ->
                val cost = if (kind == HintKind.SIZE) Rewards.HINT_SIZE_COST else Rewards.HINT_CELL_COST
                val hinted = if (kind == HintKind.SIZE) session.hintSize() else session.hintCell()
                // Charge only when the hint actually changes something.
                if (hinted != null && vm.spend(cost)) { session = hinted; vm.feedback.play(Cue.CORRECT, view) }
            },
        ),
        coins = progress.rewards.coins,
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
    val s = LocalStrings.current
    val ctx = LocalContext.current
    var code by remember { mutableStateOf(emptyList<String>()) }

    fun act(a: ConsoleAction) {
        if (cleared != null) return
        // Easter egg: the classic code on the D-pad (up up down down left right left right, A).
        val token = when (a) { is ConsoleAction.Move -> a.dir.name; ConsoleAction.A -> "A"; else -> null }
        if (token != null) {
            code = (code + token).takeLast(KONAMI.size)
            if (code == KONAMI) {
                code = emptyList()
                if (vm.unlockSecret("konami") != null) {
                    vm.feedback.play(Cue.UNLOCK, view)
                    Toast.makeText(ctx, s.secretFound + " " + s.achievementName("konami"), Toast.LENGTH_LONG).show()
                }
            }
        }
        val step = state.apply(a) ?: return
        state = step.state
        if (step.counted) moves++
        if (state.won) {
            val (stars, sum) = vm.finishConsole(game.id, level, moves, par)
            cleared = ConsoleClear(stars, moves, par, hasNext = level + 1 < game.levels.size, coins = sum.coins, bonuses = s.rewardLines(sum))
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

private val KONAMI = listOf("UP", "UP", "DOWN", "DOWN", "LEFT", "RIGHT", "LEFT", "RIGHT", "A")

@Composable
private fun RewardsRoute(vm: AppViewModel, nav: NavHostController) {
    val view = LocalView.current
    val s = LocalStrings.current
    val progress by vm.progress.collectAsStateWithLifecycle()
    var spinResult by remember { mutableStateOf<SpinResult?>(null) }
    var chestPrize by remember { mutableStateOf<Int?>(null) }
    var chestTick by remember { mutableStateOf(0) }
    var giftPrize by remember { mutableStateOf<Int?>(null) }
    val giftDay = vm.today().toEpochDay()
    var notes by remember { mutableStateOf(emptyList<String>()) }
    val r = progress.rewards
    val today = vm.today()
    val level = Rewards.level(r.xp)
    RewardsScreen(
        RewardsState(
            coins = r.coins,
            level = level,
            xpInLevel = r.xp - Rewards.xpForLevel(level),
            xpForNext = Rewards.xpForLevel(level + 1) - Rewards.xpForLevel(level),
            spinReady = Rewards.canSpin(r, today),
            spinResult = spinResult,
            chests = r.chests,
            chestWinsLeft = Rewards.WINS_PER_CHEST - r.chestProgress,
            chestPrize = chestPrize,
            missions = Rewards.missionProgress(r, today).map { (m, v) -> MissionView(m.id, v, m.target, m.reward) },
            achievements = Rewards.ACHIEVEMENTS.map { AchievementView(it.id, it.id in r.achievements, it.secret) },
            notes = notes,
            chestTick = chestTick,
            giftIndex = com.gumygam.arcabba.core.arcade.Arcade.giftIndex(progress.arcade, giftDay),
            giftReady = com.gumygam.arcabba.core.arcade.Arcade.giftReady(progress.arcade, giftDay),
            giftPrize = giftPrize,
        ),
        onSpin = {
            vm.spin()?.let { (res, sum) ->
                spinResult = res; notes = s.rewardLines(sum)
                vm.feedback.play(Cue.WHOOSH, view)
            }
        },
        onOpenChest = {
            vm.openChest()?.let { (prize, sum) -> chestPrize = prize; chestTick++; notes = s.rewardLines(sum); vm.feedback.play(Cue.UNLOCK, view) }
        },
        onBack = { nav.popBackStack() },
        onGift = { vm.claimGift()?.let { (prize, sum) -> giftPrize = prize; notes = s.rewardLines(sum); vm.feedback.play(Cue.UNLOCK, view) } },
        onCue = { vm.feedback.play(it, view) },
    )
}

@Composable
private fun StatsRoute(vm: AppViewModel, nav: NavHostController) {
    val ctx = LocalContext.current
    val s = LocalStrings.current
    val progress by vm.progress.collectAsStateWithLifecycle()
    val today = vm.today()
    val day = today.toEpochDay()
    val monthStart = today.withDayOfMonth(1).toEpochDay()
    val solvedDays = progress.records.values.mapNotNull { r -> r.solvedEpochDay.takeIf { r.solved } }
    val worlds = vm.worldStatuses(progress)
    val state = StatsState(
        solved = progress.totalSolved,
        total = worlds.sumOf { it.info.count },
        stars = progress.totalStars,
        threeStar = progress.records.values.count { it.stars == 3 },
        thisMonth = solvedDays.count { it >= monthStart },
        streak = progress.liveStreak(today),
        bestStreak = progress.bestStreak,
        freezes = progress.freezes,
        consoleCleared = progress.console.size,
        consoleTotal = ConsoleGames.size * 12,
        worlds = worlds.map { WorldStat(it.info.id, it.info.title, it.info.subtitle, it.solved, it.info.count) },
        days = (34 downTo 0).map { back -> solvedDays.count { it == day - back } },
        sudokuSolved = progress.sudokuSolved,
        sudokuDaily = progress.sudokuDaily.size,
    )
    StatsScreen(
        state,
        onShare = { shareText(ctx, s.shareStats(state.solved, state.stars, state.bestStreak) + "\n" + REPO_URL) },
        onBack = { nav.popBackStack() },
    )
}
