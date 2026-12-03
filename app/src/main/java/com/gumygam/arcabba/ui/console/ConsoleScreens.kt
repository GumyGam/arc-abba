package com.gumygam.arcabba.ui.console

import com.gumygam.arcabba.ui.components.Abba
import com.gumygam.arcabba.ui.rewards.RewardLines
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gumygam.arcabba.core.ConsoleRecord
import com.gumygam.arcabba.core.console.ConsoleGame
import com.gumygam.arcabba.core.console.Dir
import com.gumygam.arcabba.core.console.Screen
import com.gumygam.arcabba.ui.components.Stars
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.theme.LocalArcExtras

private const val LEVELS = 12

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConsoleTopBar(title: String, onBack: () -> Unit, subtitle: String? = null) {
    val s = LocalStrings.current
    TopAppBar(
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

/** Unlock rule: level i opens once level i-1 is cleared. */
fun levelOpen(records: List<ConsoleRecord?>, i: Int) = i == 0 || records[i - 1] != null

// ---------------------------------------------------------------- game picker
@Composable
fun ConsoleHomeScreen(games: List<ConsoleGame>, records: (String) -> List<ConsoleRecord?>, onGame: (String) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    Scaffold(topBar = { ConsoleTopBar(s.console, onBack) }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Text(s.consoleTagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp))
            }
            items(games, key = { it.id }) { g ->
                val recs = records(g.id)
                val stars = recs.sumOf { it?.stars ?: 0 }
                val cleared = recs.count { it != null }
                Card(
                    Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { onGame(g.id) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(76.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF07080B)), contentAlignment = Alignment.Center) {
                            PhysicalLtr { ConsolePreview(g.start(0).screen(), Modifier.padding(6.dp)) }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.gameName(g.id), style = MaterialTheme.typography.titleLarge)
                            Text(s.starsCount(stars, LEVELS * 3), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { cleared / LEVELS.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConsolePreview(screen: Screen, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.aspectRatio(screen.cols.toFloat() / screen.rows)) { drawConsole(screen) }
}

// ---------------------------------------------------------------- level picker
@Composable
fun ConsoleLevelsScreen(game: ConsoleGame, records: List<ConsoleRecord?>, onLevel: (Int) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    val stars = records.sumOf { it?.stars ?: 0 }
    Scaffold(topBar = { ConsoleTopBar(s.gameName(game.id), onBack, s.starsCount(stars, LEVELS * 3)) }) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(96.dp),
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items((0 until LEVELS).toList()) { i ->
                val open = levelOpen(records, i)
                val rec = records[i]
                val shape = RoundedCornerShape(14.dp)
                Column(
                    Modifier.clip(shape)
                        .background(if (rec != null) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                        .border(BorderStroke(if (open && rec == null) 2.dp else 1.dp,
                            if (open && rec == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), shape)
                        .clickable(enabled = open, role = Role.Button) { onLevel(i) }
                        .padding(10.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = s.level(i + 1) + ", " + when {
                                rec != null -> s.tileSolved(rec.stars)
                                open -> s.tileOpen
                                else -> s.tileLocked
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF07080B)),
                        contentAlignment = Alignment.Center) {
                        if (open) PhysicalLtr { ConsolePreview(game.start(i).screen(), Modifier.padding(4.dp)) }
                        else Icon(Icons.Filled.Lock, null, tint = extras.locked)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge)
                    if (rec != null) Stars(rec.stars, 12.dp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- play
data class PlayState(
    val gameId: String,
    val level: Int,
    val screen: Screen,
    val moves: Int,
    val par: Int,
    val best: Int?,
    val cleared: ConsoleClear?,
)

data class ConsoleClear(val stars: Int, val moves: Int, val par: Int, val hasNext: Boolean, val coins: Int = 0, val bonuses: List<String> = emptyList())

class PlayActions(
    val onDir: (Dir) -> Unit,
    val onA: () -> Unit,
    val onTap: (Int, Int) -> Unit,
    val onRestart: () -> Unit,
    val onNext: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun ConsolePlayScreen(state: PlayState, actions: PlayActions) {
    val s = LocalStrings.current
    Scaffold(topBar = { ConsoleTopBar(s.gameName(state.gameId), actions.onBack, s.level(state.level + 1)) }) { pad ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(pad).navigationBarsPadding()) {
            val landscape = maxWidth > maxHeight && maxWidth >= 600.dp
            // The handheld body: screen on top (or left), controls below (or right).
            Surface(
                Modifier.fillMaxSize().padding(12.dp),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                if (landscape) {
                    Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ScreenBezel(state, actions, Modifier.weight(1f).fillMaxHeight())
                        Spacer(Modifier.width(16.dp))
                        HandheldControls(actions.onDir, actions.onA, actions.onRestart, Modifier.width(320.dp))
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        ScreenBezel(state, actions, Modifier.weight(1f).fillMaxWidth())
                        Spacer(Modifier.height(16.dp))
                        HandheldControls(actions.onDir, actions.onA, actions.onRestart, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
    state.cleared?.let { ClearedDialog(it, actions) }
}

@Composable
private fun ScreenBezel(state: PlayState, actions: PlayActions, modifier: Modifier) {
    val s = LocalStrings.current
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF15171D)).padding(10.dp),
    ) {
        // HUD
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.moves(state.moves), color = Color.White, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            Text(
                s.par(state.par) + (state.best?.let { " · " + s.best(it) } ?: ""),
                color = Color(0xFFB6BAC6), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            PhysicalLtr { ConsoleCanvas(state.screen, actions.onDir, actions.onTap) }
        }
        val inv = state.screen.inventory
        val target = state.screen.target
        if (inv.isNotEmpty() || target != null) {
            Spacer(Modifier.height(8.dp))
            PhysicalLtr {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (target != null) PatternView(target, Modifier.fillMaxHeight())
                    if (inv.isNotEmpty()) Inventory(inv)
                }
            }
        }
    }
}

@Composable
private fun ClearedDialog(c: ConsoleClear, actions: PlayActions) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    Dialog(onDismissRequest = {}) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(24.dp).widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (c.hasNext) s.levelCleared else s.allCleared, style = MaterialTheme.typography.headlineSmall,
                    color = extras.success, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Stars(c.stars, 34.dp, animate = true)
                Spacer(Modifier.height(8.dp))
                Text(s.clearedIn(c.moves, c.par), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                RewardLines(c.coins, c.bonuses)
                Spacer(Modifier.height(18.dp))
                if (c.hasNext) {
                    Button(onClick = actions.onNext, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                        Text(s.nextLevel, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = actions.onRestart) { Text(s.playAgain) }
                    OutlinedButton(onClick = actions.onBack) { Text(s.backToGames) }
                }
            }
        }
    }
}
