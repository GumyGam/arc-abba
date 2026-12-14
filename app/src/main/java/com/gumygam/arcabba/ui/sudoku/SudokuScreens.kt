package com.gumygam.arcabba.ui.sudoku

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.core.Progression
import com.gumygam.arcabba.core.SudokuRecord
import com.gumygam.arcabba.core.sudoku.SudokuGame
import com.gumygam.arcabba.core.sudoku.SudokuSpec
import com.gumygam.arcabba.core.sudoku.formatTime
import com.gumygam.arcabba.ui.components.Confetti
import com.gumygam.arcabba.ui.components.Stars
import com.gumygam.arcabba.ui.components.pressable
import com.gumygam.arcabba.ui.components.reducedMotion
import com.gumygam.arcabba.ui.console.PhysicalLtr
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.theme.ArcPalette
import com.gumygam.arcabba.ui.theme.LocalArcExtras

// ================================================================ hub

data class PackView(val id: String, val solved: Int, val total: Int, val stars: Int)

data class SudokuHubState(
    /** Today's daily difficulty (pack id), or null while it is being generated. */
    val dailyTier: String?,
    val dailyDone: Boolean,
    /** Days of the current month with a solved daily. */
    val monthDone: Set<Int>,
    val daysInMonth: Int,
    /** 1 = Monday .. 7 = Sunday, for the first day of the month. */
    val firstWeekday: Int,
    val today: Int,
    /** "Medium · 12 · 3:20" for the unfinished game, if any. */
    val resumeLabel: String?,
    val packs: List<PackView>,
    val coins: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuHubScreen(state: SudokuHubState, onDaily: () -> Unit, onResume: () -> Unit, onPack: (String) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.sudoku) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = { Text(s.coins(state.coins), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 16.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item { DailySudokuCard(state, onDaily) }
            if (state.resumeLabel != null) item {
                Button(onClick = onResume, modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).height(56.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Spacer(Modifier.size(8.dp))
                    Text(s.resume + " · " + state.resumeLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
            items(state.packs, key = { it.id }) { PackCard(it, onPack) }
        }
    }
}

@Composable
private fun DailySudokuCard(state: SudokuHubState, onDaily: () -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    val done = state.monthDone.size
    val trophy = when {
        done >= state.daysInMonth -> 3
        done >= 15 -> 2
        done >= 5 -> 1
        else -> 0
    }
    Card(
        Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.dailySudoku, style = MaterialTheme.typography.titleLarge)
                    Text(
                        when {
                            state.dailyDone -> s.dailyDoneToday
                            state.dailyTier != null -> s.dailySudokuTier(state.dailyTier)
                            else -> s.preparing
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!state.dailyDone) Button(onClick = onDaily, enabled = state.dailyTier != null, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.PlayArrow, null)
                }
            }
            MonthCalendar(state)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.monthDaily(done, state.daysInMonth), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                if (trophy > 0) {
                    val tint = when (trophy) { 1 -> Color(0xFFCD7F32); 2 -> Color(0xFFC0C0C0); else -> extras.star }
                    Icon(Icons.Filled.EmojiEvents, null, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(s.trophy(trophy), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun MonthCalendar(state: SudokuHubState) {
    val s = LocalStrings.current
    val offset = if (s.weekStartsSunday) state.firstWeekday % 7 else state.firstWeekday - 1
    val cells = List(offset) { 0 } + (1..state.daysInMonth).toList()
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 300.dp)
            .semantics(mergeDescendants = true) { contentDescription = s.monthDaily(state.monthDone.size, state.daysInMonth) },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            s.weekdayInitials.forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (0 until 7).forEach { i ->
                    val d = week.getOrElse(i) { 0 }
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (d > 0) {
                            val done = d in state.monthDone
                            val mod = Modifier.fillMaxSize().padding(2.dp).clip(CircleShape).let {
                                when {
                                    done -> it.background(MaterialTheme.colorScheme.primary)
                                    d == state.today -> it.border(BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), CircleShape)
                                    else -> it
                                }
                            }
                            Box(mod, contentAlignment = Alignment.Center) {
                                if (done) Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                else Text("$d", style = MaterialTheme.typography.labelSmall,
                                    color = if (d > state.today) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun packColour(id: String) = when (id) {
    "mini" -> ArcPalette[3]; "beginner" -> ArcPalette[1]; "easy" -> ArcPalette[8]; "medium" -> ArcPalette[4]
    "hard" -> ArcPalette[7]; "expert" -> ArcPalette[2]; "master" -> ArcPalette[6]; else -> ArcPalette[9]
}

@Composable
private fun PackCard(p: PackView, onPack: (String) -> Unit) {
    val s = LocalStrings.current
    Card(
        Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(16.dp)).pressable { onPack(p.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(packColour(p.id)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.GridOn, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(s.packName(p.id), style = MaterialTheme.typography.titleMedium)
                Text(s.packDesc(p.id), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(
                    progress = { p.solved.toFloat() / p.total.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                )
            }
            Spacer(Modifier.size(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${p.solved}/${p.total}", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Star, null, tint = LocalArcExtras.current.star, modifier = Modifier.size(14.dp))
                    Text("${p.stars}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// ================================================================ pack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuPackScreen(packId: String, records: List<SudokuRecord?>, onLevel: (Int) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val flags = records.map { it != null }
    val firstOpen = flags.indices.firstOrNull { !flags[it] && Progression.unlocked(flags, it) } ?: 0
    val grid = rememberLazyGridState(initialFirstVisibleItemIndex = (firstOpen - 8).coerceAtLeast(0))
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(s.packName(packId), style = MaterialTheme.typography.titleMedium)
                        Text("${flags.count { it }}/${flags.size}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(68.dp),
            state = grid,
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(records) { i, rec ->
                val open = Progression.unlocked(flags, i)
                val shape = RoundedCornerShape(12.dp)
                val status = when {
                    rec != null -> s.tileSolved(rec.stars)
                    open -> s.tileOpen
                    else -> s.tileLocked
                }
                Box(
                    Modifier.aspectRatio(1f).clip(shape)
                        .background(if (rec != null) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                        .border(
                            if (i == firstOpen) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape,
                        )
                        .clickable(enabled = open, role = Role.Button) { onLevel(i) }
                        .semantics(mergeDescendants = true) { contentDescription = s.tile(i + 1, status) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!open) Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = LocalArcExtras.current.locked)
                        else {
                            Text("${i + 1}", style = MaterialTheme.typography.labelLarge)
                            if (rec != null) {
                                Stars(rec.stars, 11.dp)
                                Text(formatTime(rec.bestSeconds), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================ play

data class SudokuResult(
    val stars: Int,
    val seconds: Int,
    val newBest: Boolean,
    val coins: Int,
    val lines: List<String>,
    val hasNext: Boolean,
    val share: String?,
)

data class HintView(val title: String, val text: String, val cells: Set<Int>, val target: Int)

data class SudokuPlayState(
    val title: String,
    val game: SudokuGame,
    /** Mistakes allowed before the game ends; null = no limit. */
    val mistakeMax: Int?,
    val paused: Boolean,
    val flash: Set<Int>,
    val flashTick: Int,
    val hint: HintView?,
    val result: SudokuResult?,
    val outOfMistakes: Boolean,
    val coins: Int,
    val confetti: Int,
)

class SudokuActions(
    val onBack: () -> Unit,
    val onSelect: (Int) -> Unit,
    val onDigit: (Int) -> Unit,
    val onErase: () -> Unit,
    val onUndo: () -> Unit,
    val onNotes: () -> Unit,
    val onAutoNotes: () -> Unit,
    val onHint: () -> Unit,
    val onApplyHint: () -> Unit,
    val onCloseHint: () -> Unit,
    val onPause: (Boolean) -> Unit,
    val onNext: () -> Unit,
    val onRestart: () -> Unit,
    val onKeepGoing: () -> Unit,
    val onShare: (String) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuPlayScreen(state: SudokuPlayState, actions: SudokuActions) {
    val s = LocalStrings.current
    val g = state.game
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(state.title, style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = { IconButton(onClick = actions.onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                    actions = {
                        IconButton(onClick = { actions.onPause(!state.paused) }) {
                            Icon(if (state.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, s.pause)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            },
        ) { pad ->
            Column(
                Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        s.mistakes(g.mistakes, state.mistakeMax),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (g.mistakes > 0) LocalArcExtras.current.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Stars(g.stars, 14.dp)
                    Spacer(Modifier.size(12.dp))
                    Text(formatTime(g.seconds), style = MaterialTheme.typography.labelLarge)
                }
                Box(Modifier.fillMaxWidth().widthIn(max = 520.dp).weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    if (state.paused) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant).clickable { actions.onPause(false) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(s.paused, style = MaterialTheme.typography.headlineSmall)
                                Text(s.tapToResume, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        PhysicalLtr { SudokuBoard(g, state.flash, state.flashTick, state.hint, actions.onSelect) }
                    }
                }
                if (state.hint != null) HintPanel(state.hint, actions)
                else {
                    ToolRow(g, actions)
                    PhysicalLtr { NumberPad(g, actions.onDigit) }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        Confetti(state.confetti)
    }

    state.result?.let { r -> ResultDialog(r, actions) }
    if (state.outOfMistakes) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(s.outOfMistakes) },
            text = { Text(s.outOfMistakesBody) },
            confirmButton = {
                TextButton(onClick = actions.onKeepGoing, enabled = state.coins >= com.gumygam.arcabba.core.Rewards.SUDOKU_CONTINUE_COST) {
                    Text(s.keepGoing(com.gumygam.arcabba.core.Rewards.SUDOKU_CONTINUE_COST))
                }
            },
            dismissButton = { TextButton(onClick = actions.onRestart) { Text(s.restart) } },
        )
    }
}

@Composable
private fun ResultDialog(r: SudokuResult, actions: SudokuActions) {
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = actions.onBack,
        title = { Text(if (r.share != null) s.dailySudoku else s.levelCleared) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Stars(r.stars, 34.dp, animate = true)
                Text(s.solvedIn(formatTime(r.seconds)), style = MaterialTheme.typography.titleMedium)
                if (r.newBest) Text(s.newBest, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (r.coins > 0) Text(s.plusCoins(r.coins), style = MaterialTheme.typography.labelLarge, color = LocalArcExtras.current.star)
                r.lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
            }
        },
        confirmButton = {
            when {
                r.share != null -> TextButton(onClick = { actions.onShare(r.share) }) { Text(s.share) }
                r.hasNext -> TextButton(onClick = actions.onNext) { Text(s.nextLevel) }
                else -> TextButton(onClick = actions.onRestart) { Text(s.playAgainSudoku) }
            }
        },
        dismissButton = { TextButton(onClick = actions.onBack) { Text(s.backToPacks) } },
    )
}

@Composable
private fun HintPanel(h: HintView, actions: SudokuActions) {
    val s = LocalStrings.current
    Card(
        Modifier.fillMaxWidth().widthIn(max = 520.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lightbulb, null, Modifier.size(20.dp))
                Spacer(Modifier.size(6.dp))
                Text(h.title, style = MaterialTheme.typography.titleSmall)
            }
            Text(h.text, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = actions.onCloseHint, modifier = Modifier.weight(1f)) { Text(s.close) }
                Button(onClick = actions.onApplyHint, modifier = Modifier.weight(1f)) { Text(s.applyHint) }
            }
        }
    }
}

@Composable
private fun ToolRow(g: SudokuGame, actions: SudokuActions) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        Tool(Icons.AutoMirrored.Filled.Undo, s.undo, enabled = g.canUndo, onClick = actions.onUndo)
        Tool(Icons.AutoMirrored.Outlined.Backspace, s.erase, onClick = actions.onErase)
        Tool(Icons.Outlined.Edit, s.notes, active = g.notesMode, onClick = actions.onNotes)
        Tool(Icons.Outlined.AutoFixHigh, s.autoNotes, onClick = actions.onAutoNotes)
        Tool(Icons.Outlined.Lightbulb, s.hint, badge = "${com.gumygam.arcabba.core.Rewards.SUDOKU_HINT_COST}", onClick = actions.onHint)
    }
}

@Composable
private fun Tool(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean = true, active: Boolean = false,
                 badge: String? = null, onClick: () -> Unit) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.outline
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (active) selected = true }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
            if (badge != null) Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-4).dp).clip(CircleShape)
                    .background(LocalArcExtras.current.star).padding(horizontal = 4.dp),
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun NumberPad(g: SudokuGame, onDigit: (Int) -> Unit) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (d in 1..g.spec.n) {
            val left = g.remaining(d)
            Column(
                Modifier.weight(1f).height(62.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .alpha(if (left == 0) 0.25f else 1f)
                    .clickable(enabled = left > 0, role = Role.Button) { onDigit(d) }
                    .semantics(mergeDescendants = true) { contentDescription = s.digitButton(d, left) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "$d",
                    style = if (g.notesMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                    color = if (g.notesMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                if (left > 0) Text("$left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The board. Always laid out left to right (rows and columns are physical, not mirrored in RTL). */
@Composable
fun SudokuBoard(g: SudokuGame, flash: Set<Int>, flashTick: Int, hint: HintView?, onSelect: (Int) -> Unit) {
    val s = LocalStrings.current
    val spec = g.spec
    val n = spec.n
    val extras = LocalArcExtras.current
    val cs = MaterialTheme.colorScheme
    val reduce = reducedMotion()
    val flashK = remember(flashTick) { Animatable(if (flashTick == 0 || reduce) 0f else 1f) }
    LaunchedEffect(flashTick) { if (flashTick != 0 && !reduce) flashK.animateTo(0f, tween(750)) }

    val sel = g.selected
    val selVal = if (sel >= 0) g.values[sel] else 0
    val peers = if (sel >= 0) spec.peers[sel].toSet() else emptySet()
    val diagCells = if (spec === SudokuSpec.DIAGONAL) (0 until n).flatMap { listOf(it * n + it, it * n + (n - 1 - it)) }.toSet() else emptySet()

    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(cs.surface)
            .border(BorderStroke(2.dp, cs.onSurface.copy(alpha = 0.7f)), RoundedCornerShape(8.dp)),
    ) {
        val cell: Dp = maxWidth / n
        val density = LocalDensity.current
        val bigSp = with(density) { (cell * 0.58f).toSp() }
        val smallSp = with(density) { (cell * 0.27f).toSp() }
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until n) Row(Modifier.weight(1f)) {
                for (c in 0 until n) {
                    val i = r * n + c
                    val v = g.values[i]
                    val wrong = g.isWrong(i)
                    var bg = when {
                        i == sel -> cs.primary.copy(alpha = 0.45f)
                        hint != null && i == hint.target -> cs.secondary.copy(alpha = 0.55f)
                        hint != null && i in hint.cells -> cs.secondary.copy(alpha = 0.22f)
                        wrong -> extras.danger.copy(alpha = 0.18f)
                        selVal != 0 && v == selVal -> cs.primary.copy(alpha = 0.25f)
                        i in peers -> cs.surfaceVariant
                        i in diagCells -> cs.secondary.copy(alpha = 0.08f).compositeOver(cs.surface)
                        else -> cs.surface
                    }
                    if (i in flash && flashK.value > 0f) bg = cs.primary.copy(alpha = 0.5f * flashK.value).compositeOver(bg.compositeOver(cs.surface))
                    val noteList = if (v == 0) (1..n).filter { g.notes[i] and (1 shl (it - 1)) != 0 } else emptyList()
                    Box(
                        Modifier.weight(1f).fillMaxSize().background(bg)
                            .clickable(role = Role.Button) { onSelect(i) }
                            .semantics {
                                contentDescription = s.cellLabel(r + 1, c + 1, v.takeIf { it != 0 }, g.isGiven(i), wrong, noteList)
                                if (i == sel) selected = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (v != 0) {
                            Text(
                                "$v",
                                fontSize = bigSp,
                                fontWeight = if (g.isGiven(i)) FontWeight.SemiBold else FontWeight.Medium,
                                color = when {
                                    wrong -> extras.danger
                                    g.isGiven(i) -> cs.onSurface
                                    else -> cs.secondary
                                },
                            )
                        } else if (noteList.isNotEmpty()) {
                            val cols = 3
                            val rows = (n + cols - 1) / cols
                            Column(Modifier.fillMaxSize().padding(1.dp)) {
                                for (nr in 0 until rows) Row(Modifier.weight(1f)) {
                                    for (nc in 0 until cols) {
                                        val d = nr * cols + nc + 1
                                        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                            if (d <= n && d in noteList) Text(
                                                "$d", fontSize = smallSp,
                                                fontWeight = if (d == selVal) FontWeight.Bold else FontWeight.Normal,
                                                color = if (d == selVal) cs.primary else cs.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // Grid lines on top: thin between cells, thick between boxes.
        val thin = cs.outlineVariant
        val thick = cs.onSurface.copy(alpha = 0.7f)
        Canvas(Modifier.fillMaxSize()) {
            val step = size.width / n
            for (k in 1 until n) {
                val vBox = k % spec.boxCols == 0
                val hBox = k % spec.boxRows == 0
                drawLine(if (vBox) thick else thin, Offset(k * step, 0f), Offset(k * step, size.height), strokeWidth = if (vBox) 2.dp.toPx() else 0.6.dp.toPx())
                drawLine(if (hBox) thick else thin, Offset(0f, k * step), Offset(size.width, k * step), strokeWidth = if (hBox) 2.dp.toPx() else 0.6.dp.toPx())
            }
        }
    }
}
