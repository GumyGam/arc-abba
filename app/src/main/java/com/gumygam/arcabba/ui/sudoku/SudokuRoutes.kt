package com.gumygam.arcabba.ui.sudoku

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import com.gumygam.arcabba.core.Progression
import com.gumygam.arcabba.core.Rewards
import com.gumygam.arcabba.core.sudoku.SudokuDaily
import com.gumygam.arcabba.core.sudoku.SudokuGame
import com.gumygam.arcabba.core.sudoku.SudokuHint
import com.gumygam.arcabba.core.sudoku.SudokuSpec
import com.gumygam.arcabba.core.sudoku.SudokuTier
import com.gumygam.arcabba.core.sudoku.formatTime
import com.gumygam.arcabba.feedback.Cue
import com.gumygam.arcabba.ui.AppViewModel
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.i18n.Strings
import com.gumygam.arcabba.ui.i18n.rewardLines
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth

private const val REPO_URL = "https://github.com/GumyGam/arc-abba"

/** Keys: "<pack>:<index>" for a bundled level, "daily:<epochDay>" for a Daily Sudoku. */
fun NavHostController.playSudoku(key: String) = navigate("sudoku/play/$key")

private fun keyLabel(s: Strings, key: String): String {
    val (a, b) = key.split(':').let { it[0] to it.getOrElse(1) { "0" } }
    return if (a == "daily") s.dailySudoku else s.sudokuLevel(a, (b.toIntOrNull() ?: 0) + 1)
}

@Composable
fun SudokuHubRoute(vm: AppViewModel, nav: NavHostController) {
    val s = LocalStrings.current
    val progress by vm.progress.collectAsStateWithLifecycle()
    val daily by vm.sudokuDaily.collectAsStateWithLifecycle()
    val save by vm.sudokuSave.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.ensureSudokuDaily() }
    val today = vm.today()
    val ym = YearMonth.from(today)
    val monthStart = ym.atDay(1).toEpochDay()
    val packs = vm.sudokuRepo.packs
    val dailyKey = SudokuDaily.key(today.toEpochDay())
    // A save from an older day's daily can't be resumed: the daily it belongs to is gone.
    val resumable = save?.takeIf { sv -> !sv.key.startsWith("daily:") || sv.key == dailyKey }
    SudokuHubScreen(
        state = SudokuHubState(
            dailyTier = daily?.takeIf { it.first == today.toEpochDay() }?.let { SudokuDaily.tier(today.dayOfWeek.value).name.lowercase() },
            dailyDone = today.toEpochDay() in progress.sudokuDaily,
            monthDone = progress.sudokuDaily.filter { it in monthStart until monthStart + ym.lengthOfMonth() }
                .map { (it - monthStart + 1).toInt() }.toSet(),
            daysInMonth = ym.lengthOfMonth(),
            firstWeekday = ym.atDay(1).dayOfWeek.value,
            today = today.dayOfMonth,
            resumeLabel = resumable?.let { keyLabel(s, it.key) + " · " + formatTime(it.seconds) },
            packs = packs.map { p ->
                val recs = p.levels.indices.mapNotNull { progress.sudoku["${p.id}:$it"] }
                PackView(p.id, recs.size, p.levels.size, recs.sumOf { it.stars })
            },
            coins = progress.rewards.coins,
        ),
        onDaily = { nav.playSudoku(dailyKey) },
        onResume = { resumable?.let { nav.playSudoku(it.key) } },
        onPack = { nav.navigate("sudoku/pack/$it") },
        onBack = { nav.popBackStack() },
    )
}

@Composable
fun SudokuPackRoute(vm: AppViewModel, nav: NavHostController, packId: String) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val pack = vm.sudokuRepo.pack(packId)
    SudokuPackScreen(
        packId = packId,
        records = pack.levels.indices.map { progress.sudoku["$packId:$it"] },
        onLevel = { nav.playSudoku("$packId:$it") },
        onBack = { nav.popBackStack() },
    )
}

/** What is being played: grid, answer, tier. Null while the daily is still being generated. */
private class Level(val spec: SudokuSpec, val givens: IntArray, val solution: IntArray, val tier: SudokuTier, val nextKey: String?)

@Composable
fun SudokuPlayRoute(vm: AppViewModel, nav: NavHostController, key: String) {
    val s = LocalStrings.current
    val daily by vm.sudokuDaily.collectAsStateWithLifecycle()
    val parts = key.split(':')
    val level: Level? = remember(key, daily) {
        if (parts.size != 2) return@remember null
        val idx = parts[1].toLongOrNull() ?: return@remember null
        if (parts[0] == "daily") {
            val d = daily?.takeIf { it.first == idx } ?: return@remember null
            Level(SudokuSpec.CLASSIC, d.second.givens, d.second.solution, SudokuDaily.tier(LocalDate.ofEpochDay(idx).dayOfWeek.value), null)
        } else {
            val pack = runCatching { vm.sudokuRepo.pack(parts[0]) }.getOrNull() ?: return@remember null
            val lv = pack.levels.getOrNull(idx.toInt()) ?: return@remember null
            val next = if (idx + 1 < pack.levels.size) "${pack.id}:${idx + 1}" else null
            Level(pack.sudokuSpec, lv.givens(), lv.solution(), pack.tier, next)
        }
    }
    if (level == null) {
        // Only the daily can be pending (it is generated in the background); anything else is a bad key.
        if (parts.getOrNull(0) == "daily") {
            LaunchedEffect(Unit) { vm.ensureSudokuDaily() }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }
    PlayLevel(vm, nav, key, level)
}

@Composable
private fun PlayLevel(vm: AppViewModel, nav: NavHostController, key: String, level: Level) {
    val s = LocalStrings.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    var round by remember { mutableIntStateOf(0) }
    var game by remember(key, round) {
        mutableStateOf(SudokuGame.start(key, level.spec, level.givens, level.solution, vm.sudokuSave.value))
    }
    var paused by remember(key, round) { mutableStateOf(false) }
    var flash by remember(key, round) { mutableStateOf(emptySet<Int>()) }
    var flashTick by remember(key, round) { mutableIntStateOf(0) }
    var hint by remember(key, round) { mutableStateOf<SudokuHint?>(null) }
    var result by remember(key, round) { mutableStateOf<SudokuResult?>(null) }
    var outOfMistakes by remember(key, round) { mutableStateOf(false) }
    var extra by remember(key, round) { mutableIntStateOf(0) }
    var confetti by remember { mutableIntStateOf(0) }
    val limit = if (settings.sudokuMistakeLimit) SudokuGame.MISTAKE_LIMIT + extra else null
    val running = !paused && result == null && !outOfMistakes && !game.solved

    // Clock: ticks only while the screen is in front and the game is live.
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(key, round, running) {
        if (!running) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { delay(1000); game = game.tick() }
        }
    }

    val latest by rememberUpdatedState(game)
    val done by rememberUpdatedState(result != null)
    fun persist() { if (!done && !latest.solved) vm.saveSudoku(latest.toSave()) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { persist() }
    DisposableEffect(key, round) { onDispose { persist() } }

    fun finish(g: SudokuGame) {
        val bestBefore = progress.sudoku[key]?.bestSeconds
        val sum = vm.finishSudoku(key, g.stars, g.seconds, level.tier)
        val isDaily = key.startsWith("daily:")
        val share = if (isDaily) buildString {
            append("ARC-Abba · ").append(s.dailySudoku).append(" · ").append(LocalDate.ofEpochDay(key.substringAfter(':').toLong())).append('\n')
            append("⭐".repeat(g.stars)).append(" · ⏱ ").append(formatTime(g.seconds)).append('\n')
            append(s.packName(level.tier.name.lowercase())).append('\n').append(REPO_URL)
        } else null
        result = SudokuResult(g.stars, g.seconds, newBest = bestBefore != null && g.seconds < bestBefore, coins = sum.coins,
            lines = s.rewardLines(sum), hasNext = level.nextKey != null, share = share)
        confetti++
        vm.feedback.play(Cue.SOLVED, view)
    }

    fun handle(g: SudokuGame, ev: SudokuGame.Event, d: Int) {
        game = g
        when (ev) {
            SudokuGame.Event.NONE -> return
            SudokuGame.Event.NOTE -> vm.feedback.play(Cue.TAP, view)
            SudokuGame.Event.CORRECT -> vm.feedback.note(d, view)
            SudokuGame.Event.MISTAKE -> {
                vm.feedback.play(Cue.WRONG, view)
                if (limit != null && g.mistakes >= limit) outOfMistakes = true
            }
            is SudokuGame.Event.HOUSE -> {
                flash = ev.houses.flatMap { it.cells.toList() }.toSet(); flashTick++
                vm.feedback.play(Cue.CORRECT, view)
            }
            SudokuGame.Event.SOLVED -> { finish(g); return }
        }
        vm.saveSudoku(g.toSave())
    }

    val hintView = hint?.let { h -> hintView(s, h, level.spec) }

    SudokuPlayScreen(
        state = SudokuPlayState(
            title = keyLabel(s, key),
            game = game,
            mistakeMax = limit,
            paused = paused,
            flash = flash,
            flashTick = flashTick,
            hint = hintView,
            result = result,
            outOfMistakes = outOfMistakes,
            coins = progress.rewards.coins,
            confetti = confetti,
        ),
        actions = SudokuActions(
            onBack = { nav.popBackStack() },
            onSelect = { if (running) game = game.select(it) },
            onDigit = { d -> if (running && hint == null) game.input(d, settings.sudokuAutoRemoveNotes).let { (g, ev) -> handle(g, ev, d) } },
            onErase = { if (running) { game = game.erase(); vm.saveSudoku(game.toSave()) } },
            onUndo = { if (running) { game = game.undo(); vm.saveSudoku(game.toSave()) } },
            onNotes = { game = game.toggleNotes() },
            onAutoNotes = { if (running) { game = game.autoNotes(); vm.feedback.play(Cue.TAP, view) } },
            onHint = {
                if (running && hint == null) {
                    val h = game.hint()
                    when {
                        h == null -> Unit
                        !vm.spend(Rewards.SUDOKU_HINT_COST) -> Toast.makeText(ctx, s.notEnoughCoins, Toast.LENGTH_SHORT).show()
                        else -> {
                            hint = h
                            // Seeing a hint counts toward the stars, even if it is not filled in.
                            game = game.copy(hints = game.hints + 1, selected = hintTarget(h))
                            vm.feedback.play(Cue.TAP, view)
                        }
                    }
                }
            },
            onApplyHint = {
                val h = hint
                hint = null
                when (h) {
                    is SudokuHint.Wrong -> { game = game.select(h.cell).erase(); vm.saveSudoku(game.toSave()) }
                    is SudokuHint.Place -> game.select(h.cell).copy(notesMode = false).input(h.digit, settings.sudokuAutoRemoveNotes).let { (g, ev) -> handle(g, ev, h.digit) }
                    is SudokuHint.Reveal -> game.select(h.cell).copy(notesMode = false).input(h.digit, settings.sudokuAutoRemoveNotes).let { (g, ev) -> handle(g, ev, h.digit) }
                    null -> Unit
                }
            },
            onCloseHint = { hint = null },
            onPause = { paused = it },
            onNext = {
                val next = level.nextKey
                nav.popBackStack()
                if (next != null) nav.playSudoku(next)
            },
            onRestart = { vm.saveSudoku(null); round++ },
            onKeepGoing = {
                if (vm.spend(Rewards.SUDOKU_CONTINUE_COST)) { extra++; outOfMistakes = false }
            },
            onShare = { text ->
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
                runCatching { ctx.startActivity(android.content.Intent.createChooser(send, null)) }
            },
        ),
    )
}

private fun hintTarget(h: SudokuHint) = when (h) {
    is SudokuHint.Wrong -> h.cell
    is SudokuHint.Place -> h.cell
    is SudokuHint.Reveal -> h.cell
}

private fun hintView(s: Strings, h: SudokuHint, spec: SudokuSpec): HintView = when (h) {
    is SudokuHint.Wrong -> HintView(s.hint, s.hintWrong, setOf(h.cell), h.cell)
    is SudokuHint.Reveal -> HintView(s.hint, s.hintReveal(h.digit), setOf(h.cell), h.cell)
    is SudokuHint.Place -> {
        val houseName = h.house?.let { s.houseName(it.kind.name, it.index) }
        val text = (h.via?.let { s.hintVia(it.name) + " " } ?: "") + s.hintPlace(h.tech.name, houseName, h.digit)
        val cells = (h.house?.cells?.toSet() ?: spec.peers[h.cell].toSet()) + h.focus.toSet()
        HintView(s.techName(h.tech.name), text, cells, h.cell)
    }
}
