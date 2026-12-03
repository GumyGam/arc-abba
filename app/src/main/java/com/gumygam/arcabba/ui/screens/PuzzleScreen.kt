package com.gumygam.arcabba.ui.screens

import kotlinx.coroutines.delay
import com.gumygam.arcabba.ui.components.drawGlyph
import com.gumygam.arcabba.ui.components.LocalGridStyle
import com.gumygam.arcabba.ui.components.Mood
import com.gumygam.arcabba.ui.components.Abba
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import com.gumygam.arcabba.ui.rewards.RewardLines
import com.gumygam.arcabba.ui.rewards.CoinChip
import com.gumygam.arcabba.core.Rewards
import androidx.compose.material.icons.outlined.Lightbulb
import com.gumygam.arcabba.ui.i18n.LocalStrings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gumygam.arcabba.core.Example
import com.gumygam.arcabba.core.Grid
import com.gumygam.arcabba.core.Rules
import com.gumygam.arcabba.core.Session
import com.gumygam.arcabba.core.SubmitResult
import com.gumygam.arcabba.core.Tool
import com.gumygam.arcabba.ui.components.Confetti
import com.gumygam.arcabba.ui.components.EditableGrid
import com.gumygam.arcabba.ui.components.GridPreview
import com.gumygam.arcabba.ui.components.Stars
import com.gumygam.arcabba.ui.components.reducedMotion
import com.gumygam.arcabba.ui.theme.ArcPalette
import com.gumygam.arcabba.ui.theme.LocalArcExtras

/** What the result sheet shows once every test is finished. */
data class Finish(
    val solved: Boolean, val stars: Int, val unlockedWorld: String?, val streak: Int?,
    val coins: Int = 0, val bonuses: List<String> = emptyList(),
    /** Spoiler-free text for the share sheet (daily puzzles). */
    val shareText: String? = null,
)

/** Colour highlighted by a long-press on the palette; every grid on the screen dims the others. */
class ColourFocus(val colour: Int?, val set: (Int?) -> Unit)

val LocalColourFocus = compositionLocalOf { ColourFocus(null) {} }

enum class HintKind { SIZE, CELL }

class PuzzleActions(
    val onBack: () -> Unit,
    /** Apply an edit to the latest session (never a captured copy). */
    val update: ((Session) -> Session) -> Unit,
    val onSubmit: () -> Unit,
    val onNext: () -> Unit,
    val onRetry: () -> Unit,
    val onStroke: () -> Unit,
    val onHint: (HintKind) -> Unit = {},
    val onShare: (String) -> Unit = {},
)

@Composable
fun PuzzleScreen(
    title: String,
    session: Session,
    lastResult: SubmitResult?,
    resultTick: Int,
    finish: Finish?,
    actions: PuzzleActions,
    coins: Int = 0,
) {
    var focus by remember { mutableStateOf<Int?>(null) }
    val base = LocalGridStyle.current
    CompositionLocalProvider(
        LocalGridStyle provides base.copy(focus = focus),
        LocalColourFocus provides ColourFocus(focus) { focus = it },
    ) { PuzzleContent(title, session, lastResult, resultTick, finish, actions, coins) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzleContent(
    title: String,
    session: Session,
    lastResult: SubmitResult?,
    resultTick: Int,
    finish: Finish?,
    actions: PuzzleActions,
    coins: Int = 0,
) {
    var hintsOpen by remember { mutableStateOf(false) }
    val s = LocalStrings.current
    var expanded by remember { mutableStateOf<Int?>(null) } // example index, or -1 for the test input
    val shake = remember { Animatable(0f) }
    val calm = reducedMotion()
    LaunchedEffect(resultTick) {
        if (!calm && (lastResult is SubmitResult.Wrong || lastResult == SubmitResult.OutOfTries)) {
            for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, spring(stiffness = Spring.StiffnessHigh))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            session.puzzle.family?.let { s.familyPrompt(it) } ?: s.puzzleSubtitle(session.puzzle.train.size, session.puzzle.test.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = { IconButton(onClick = actions.onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = {
                    IconButton(onClick = { hintsOpen = true }) { Icon(Icons.Outlined.Lightbulb, s.hints) }
                    TriesPips(session.attempt.triesLeft, session.attempt.solved)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(pad)) {
            val landscape = maxWidth > maxHeight && maxWidth >= 600.dp
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TestInputCard(session) { expanded = -1 }
                        session.puzzle.train.forEachIndexed { i, ex -> ExampleCard(i, ex, Modifier.fillMaxWidth()) { expanded = i } }
                    }
                    Column(Modifier.weight(0.58f).fillMaxHeight()) {
                        Workbench(session, lastResult, shake.value, actions, Modifier.weight(1f), if (finish?.solved == true) resultTick else 0)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    // Test input is pinned on the left; examples scroll beside it.
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TestInputCard(session, Modifier.width(128.dp).height(128.dp)) { expanded = -1 }
                        Row(
                            Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            session.puzzle.train.forEachIndexed { i, ex ->
                                ExampleCard(i, ex, Modifier.width(220.dp).height(128.dp)) { expanded = i }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Workbench(session, lastResult, shake.value, actions, Modifier.weight(1f).padding(horizontal = 12.dp), if (finish?.solved == true) resultTick else 0)
                }
            }
            Confetti(if (finish?.solved == true) resultTick else 0)
        }
    }

    expanded?.let { i ->
        val ex = if (i >= 0) session.puzzle.train[i] else null
        ZoomDialog(
            title = if (ex != null) s.example(i + 1) else s.testInput,
            input = ex?.input ?: session.testInput,
            output = ex?.output,
            onDismiss = { expanded = null },
        )
    }
    // Solved: let the grid play its wave before the result appears.
    var showResult by remember(finish) { mutableStateOf(finish == null || !finish.solved || calm) }
    LaunchedEffect(finish) { if (finish?.solved == true && !showResult) { delay(700); showResult = true } }
    if (finish != null && showResult) ResultDialog(finish, session, actions)
    if (hintsOpen && finish == null) HintDialog(session, coins, actions) { hintsOpen = false }
}

@Composable
private fun TriesPips(left: Int, solved: Boolean) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    Row(
        Modifier.padding(end = 12.dp).semantics(mergeDescendants = true) {
            contentDescription = if (solved) s.solved else s.triesLeft(left, Rules.TRIES)
        },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (solved) Icon(Icons.Filled.Check, null, tint = extras.success)
        else repeat(Rules.TRIES) { i ->
            Box(
                Modifier.size(10.dp).clip(CircleShape)
                    .background(if (i < left) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
            )
        }
    }
}

@Composable
private fun ExampleCard(i: Int, ex: Example, modifier: Modifier, onClick: () -> Unit) {
    val s = LocalStrings.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(8.dp)) {
            Text(s.example(i + 1).uppercase(s.locale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().heightIn(max = 160.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { GridPreview(ex.input, label = s.exampleInput(i + 1)) }
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward, null,
                    Modifier.padding(horizontal = 4.dp).size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { GridPreview(ex.output, label = s.exampleOutput(i + 1)) }
            }
        }
    }
}

@Composable
private fun TestInputCard(session: Session, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val s = LocalStrings.current
    Surface(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
    ) {
        Column(Modifier.padding(8.dp)) {
            Text(s.testInput.uppercase(s.locale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().heightIn(max = 160.dp), contentAlignment = Alignment.Center) {
                GridPreview(session.testInput, label = s.testInput)
            }
        }
    }
}

@Composable
private fun Workbench(session: Session, lastResult: SubmitResult?, shakeX: Float, actions: PuzzleActions, modifier: Modifier, celebrate: Int = 0) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    Column(modifier.navigationBarsPadding()) {
        if (session.puzzle.test.size > 1) {
            TabRow(selectedTabIndex = session.testIndex, containerColor = MaterialTheme.colorScheme.background) {
                session.puzzle.test.indices.forEach { i ->
                    val a = session.attempts[i]
                    Tab(
                        selected = session.testIndex == i,
                        onClick = { actions.update { it.selectTest(i) } },
                        text = { Text(s.test(i + 1) + when { a.solved -> " ✓"; a.failed -> " ✕"; else -> "" }) },
                    )
                }
            }
        }
        SizeBar(session, actions)
        Box(
            Modifier.weight(1f).fillMaxWidth().offset { IntOffset(shakeX.toInt(), 0) }.padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            val locked = session.attempt.solved || session.attempt.failed
            EditableGrid(
                grid = session.grid,
                paintsImmediately = session.tool == Tool.PENCIL,
                onTouch = { r, c -> if (!locked) { actions.update { it.touch(r, c) }; actions.onStroke() } },
                onDrag = { r, c -> if (!locked) { actions.update { it.drag(r, c) }; actions.onStroke() } },
                onRelease = { actions.update { it.endStroke() } },
                onCancel = { actions.update { it.cancelStroke() } },
                onTap = { r, c -> if (!locked) { actions.update { it.touch(r, c) }; actions.onStroke() } },
                modifier = Modifier.fillMaxSize(),
                celebrate = celebrate,
            )
        }
        ToolRow(session, actions)
        Spacer(Modifier.height(6.dp))
        Palette(session.colour) { c -> actions.update { it.selectColour(c) } }
        Spacer(Modifier.height(8.dp))
        AnimatedVisibility(
            visible = lastResult is SubmitResult.Wrong,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            val w = lastResult as? SubmitResult.Wrong
            Text(
                when {
                    w == null -> ""
                    else -> s.wrong(w.triesLeft, w.sizeMismatch)
                },
                color = extras.danger,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            )
        }
        val done = session.attempt.solved || session.attempt.failed
        Button(
            onClick = actions.onSubmit,
            enabled = !done,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Filled.Check, null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (done) (if (session.attempt.solved) s.solved else s.outOfTries)
                else s.checkAnswer,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SizeBar(session: Session, actions: PuzzleActions) {
    val s = LocalStrings.current
    val g = session.grid
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(s.yourAnswer.uppercase(s.locale), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Stepper(s.rows, g.rows, { actions.update { it.resize(g.rows - 1, g.cols) } }, { actions.update { it.resize(g.rows + 1, g.cols) } })
        Spacer(Modifier.width(6.dp))
        Text("×", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(6.dp))
        Stepper(s.columns, g.cols, { actions.update { it.resize(g.rows, g.cols - 1) } }, { actions.update { it.resize(g.rows, g.cols + 1) } })
    }
}

@Composable
private fun Stepper(label: String, value: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMinus, enabled = value > 1, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Remove, s.fewer(label), Modifier.size(16.dp))
        }
        Text("$value", style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { contentDescription = s.countOf(value, label) })
        IconButton(onClick = onPlus, enabled = value < Grid.MAX, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Add, s.more(label), Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ToolRow(session: Session, actions: PuzzleActions) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        ToolToggle(Icons.Filled.Edit, s.pencil, session.tool == Tool.PENCIL) { actions.update { it.selectTool(Tool.PENCIL) } }
        ToolToggle(Icons.Filled.FormatColorFill, s.fill, session.tool == Tool.FILL) { actions.update { it.selectTool(Tool.FILL) } }
        ToolToggle(Icons.Filled.Colorize, s.pickColour, session.tool == Tool.PICKER) { actions.update { it.selectTool(Tool.PICKER) } }
        IconButton(onClick = { actions.update { it.copyInput() } }) { Icon(Icons.Filled.ContentCopy, s.copyInput) }
        IconButton(onClick = { actions.update { it.clear() } }) { Icon(Icons.Outlined.DeleteSweep, s.clearGrid) }
        IconButton(onClick = { actions.update { it.undo() } }, enabled = session.history.canUndo) {
            Icon(Icons.AutoMirrored.Filled.Undo, s.undo)
        }
        IconButton(onClick = { actions.update { it.redo() } }, enabled = session.history.canRedo) {
            Icon(Icons.AutoMirrored.Filled.Redo, s.redo)
        }
    }
}

@Composable
private fun ToolToggle(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    FilledTonalIconToggleButton(checked = selected, onCheckedChange = { onClick() }) { Icon(icon, label) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Palette(selected: Int, onPick: (Int) -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    val symbols = LocalGridStyle.current.symbols
    val focus = LocalColourFocus.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (c in 0 until Grid.COLOURS) {
            val isSel = c == selected
            val dim = focus.colour != null && focus.colour != c
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ArcPalette[c].copy(alpha = if (dim) 0.3f else 1f))
                    .border(
                        if (isSel) 3.dp else 1.dp,
                        if (isSel) MaterialTheme.colorScheme.onBackground else extras.gridFrame,
                        RoundedCornerShape(8.dp),
                    )
                    .combinedClickable(
                        role = Role.RadioButton,
                        onLongClick = { focus.set(if (focus.colour == c) null else c) }, // highlight this colour everywhere
                        onClick = { focus.set(null); onPick(c) },
                    )
                    .drawBehind { if (symbols && !dim) drawGlyph(c, Offset((size.width - size.height) / 2, 0f), size.height) }
                    .semantics { contentDescription = s.colourNames[c]; this.selected = isSel },
                contentAlignment = Alignment.Center,
            ) {
                if (isSel && !symbols) Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = if (c in listOf(0, 1, 2, 6, 9)) Color.White else Color.Black)
            }
        }
    }
}

@Composable
private fun ZoomDialog(title: String, input: Grid, output: Grid?, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().heightIn(max = 300.dp), contentAlignment = Alignment.Center) { GridPreview(input, label = title) }
                if (output != null) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.padding(8.dp).size(20.dp))
                    Box(Modifier.fillMaxWidth().heightIn(max = 300.dp), contentAlignment = Alignment.Center) { GridPreview(output, label = title) }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss) { Text(s.close) }
            }
        }
    }
}

@Composable
private fun ResultDialog(finish: Finish, session: Session, actions: PuzzleActions) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    var reveal by remember { mutableIntStateOf(-1) }
    Dialog(onDismissRequest = {}) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(24.dp).widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Abba(if (finish.solved) Mood.HAPPY else Mood.SAD, 56.dp)
                Spacer(Modifier.height(6.dp))
                AnimatedVisibility(visible = true, enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn()) {
                    Text(
                        if (finish.solved) s.solvedTitle else s.outOfTries,
                        style = MaterialTheme.typography.displaySmall,
                        color = if (finish.solved) extras.success else extras.danger,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (finish.solved) {
                    Stars(finish.stars, 34.dp, animate = true)
                    Spacer(Modifier.height(10.dp))
                    finish.streak?.let { Text(s.dailyStreak(it), style = MaterialTheme.typography.titleMedium) }
                    finish.unlockedWorld?.let { Text(s.worldUnlocked(it), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.height(6.dp))
                    RewardLines(finish.coins, finish.bonuses)
                } else {
                    Text(
                        s.failNote,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (reveal < 0) {
                        TextButton(onClick = { reveal = session.attempts.indexOfFirst { it.failed }.coerceAtLeast(0) }) { Text(s.showAnswer) }
                    } else {
                        Box(Modifier.fillMaxWidth().heightIn(max = 220.dp), contentAlignment = Alignment.Center) {
                            GridPreview(session.puzzle.test[reveal].output, label = s.correctAnswer)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(onClick = actions.onNext, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Text(s.nextPuzzle, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    finish.shareText?.let { t -> OutlinedButton(onClick = { actions.onShare(t) }) { Text(s.share) } }
                    if (!finish.solved && reveal < 0) OutlinedButton(onClick = actions.onRetry) { Text(s.retry) }
                    OutlinedButton(onClick = actions.onBack, colors = ButtonDefaults.outlinedButtonColors()) { Text(s.backToMap) }
                }
            }
        }
    }
}

@Composable
private fun HintDialog(session: Session, coins: Int, actions: PuzzleActions, onClose: () -> Unit) {
    val s = LocalStrings.current
    val canSize = session.hintSize() != null
    val canCell = session.hintCell() != null
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp).widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.hints, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    CoinChip(coins)
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { actions.onHint(HintKind.SIZE) }, enabled = canSize && coins >= Rewards.HINT_SIZE_COST,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(s.hintSize(Rewards.HINT_SIZE_COST)) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { actions.onHint(HintKind.CELL) }, enabled = canCell && coins >= Rewards.HINT_CELL_COST,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text(s.hintCell(Rewards.HINT_CELL_COST)) }
                Spacer(Modifier.height(10.dp))
                val note = when {
                    !canSize && !canCell -> s.hintNothing
                    coins < minOf(Rewards.HINT_SIZE_COST, Rewards.HINT_CELL_COST) -> s.notEnoughCoins
                    else -> s.hintNote
                }
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onClose) { Text(s.close) }
            }
        }
    }
}
