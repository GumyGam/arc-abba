package com.gumygam.arcabba.ui.screens

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.gumygam.arcabba.ui.components.pressable
import com.gumygam.arcabba.ui.components.Mood
import com.gumygam.arcabba.ui.components.Abba
import com.gumygam.arcabba.ui.rewards.LevelRow
import com.gumygam.arcabba.ui.rewards.CoinChip
import com.gumygam.arcabba.ui.i18n.LocalStrings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.core.Grid
import com.gumygam.arcabba.core.Progression
import com.gumygam.arcabba.ui.WorldStatus
import com.gumygam.arcabba.ui.components.GridPreview
import com.gumygam.arcabba.ui.theme.ArcPalette
import com.gumygam.arcabba.ui.theme.LocalArcExtras

data class DailyView(val preview: Grid, val done: Boolean)

data class HomeState(
    val totalSolved: Int,
    val totalPuzzles: Int,
    val totalStars: Int,
    val streak: Int,
    val bestStreak: Int,
    val dailyLabel: String,
    /** Today's easy / medium / hard puzzles. */
    val dailies: List<DailyView>,
    val continueLabel: String?,
    val worlds: List<WorldStatus>,
    val consoleStars: Int = 0,
    val consoleMaxStars: Int = 180,
    val coins: Int = 0,
    val level: Int = 1,
    val xpInLevel: Int = 0,
    val xpForNext: Int = 40,
    val missionsDone: Int = 0,
    val spinReady: Boolean = false,
    val chests: Int = 0,
    val freezes: Int = 0,
    /** Missions, spin and chests stay off the home screen until a new player has a few wins. */
    val showMeta: Boolean = true,
    val sudokuSolved: Int = 0,
    val sudokuTotal: Int = 1000,
    val sudokuDailyDone: Boolean = false,
)

@Composable
fun HomeScreen(
    state: HomeState,
    onDaily: (Int) -> Unit,
    onContinue: () -> Unit,
    onWorld: (String) -> Unit,
    onSettings: () -> Unit,
    onConsole: () -> Unit = {},
    onSudoku: () -> Unit = {},
    onRewards: () -> Unit = {},
    onStats: () -> Unit = {},
    onArcade: () -> Unit = {},
    onPoke: () -> Boolean = { false },
) {
    val s = LocalStrings.current
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { Header(onSettings, state.coins, onRewards, onPoke) }
        item { StatsRow(state, onStats) }
        item { DailyCard(state, onDaily) }
        if (state.continueLabel != null) item {
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).height(56.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, null)
                Spacer(Modifier.size(8.dp))
                Text(s.continueTo(state.continueLabel), style = MaterialTheme.typography.labelLarge)
            }
        }
        item { com.gumygam.arcabba.ui.arcade.ArcadeBanner(onArcade) }
        item { RewardsCard(state, onRewards) }
        item { SudokuCard(state, onSudoku) }
        item { ConsoleCard(state, onConsole) }
        item {
            Text(
                s.worlds,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(top = 4.dp),
            )
        }
        items(state.worlds, key = { it.info.id }) { w ->
            val prev = state.worlds.getOrNull(w.position - 1)
            WorldCard(w, prev?.info?.title, onWorld)
        }
    }
    }
}

@Composable
private fun Header(onSettings: () -> Unit, coins: Int, onRewards: () -> Unit, onPoke: () -> Boolean) {
    val s = LocalStrings.current
    val fx = com.gumygam.arcabba.ui.fx.LocalFx.current
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    // Easter egg: Abba hops when tapped, and the seventh tap is rewarded once.
    var pokes by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var happyUntil by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var at by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    androidx.compose.runtime.LaunchedEffect(pokes) { if (pokes > 0) { kotlinx.coroutines.delay(1400); happyUntil = pokes } }
    Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), verticalAlignment = Alignment.CenterVertically) {
        Abba(
            if (pokes > happyUntil) Mood.HAPPY else Mood.IDLE, 44.dp,
            Modifier.onGloballyPositioned { at = it.boundsInRoot().center }
                .clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                    pokes++
                    fx.sparkle(at, 6, px = density)
                    if (pokes % 7 == 0 && onPoke()) fx.confetti(at, 90, density)
                },
        )
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text("ARC-Abba", style = MaterialTheme.typography.displaySmall)
            Text(
                s.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        CoinChip(coins, Modifier.onGloballyPositioned { fx.coinTarget = it.boundsInRoot().center }.clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onRewards))
        IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, s.settings) }
    }
}

@Composable
private fun Logo() {
    val cells = listOf(1, -1, 1, -1, 4, -1, 2, -1, 3)
    Column(Modifier.clip(RoundedCornerShape(8.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (r in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (c in 0 until 3) {
                val v = cells[r * 3 + c]
                Box(
                    Modifier.size(11.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (v < 0) MaterialTheme.colorScheme.surfaceVariant else ArcPalette[v]),
                )
            }
        }
    }
}

@Composable
private fun StatsRow(state: HomeState, onStats: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(14.dp)).pressable(onClick = onStats)
            .semantics { contentDescription = s.stats },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Stat(Icons.Filled.CheckCircle, "${state.totalSolved}", s.solvedOf(state.totalPuzzles), Modifier.weight(1f))
        Stat(Icons.Outlined.Star, "${state.totalStars}", s.stars, Modifier.weight(1f))
        Stat(Icons.Outlined.LocalFireDepartment, "${state.streak}",
            s.streakLabel(state.bestStreak) + if (state.freezes > 0) "\n❄ " + s.freezes(state.freezes) else "", Modifier.weight(1f))
    }
}

@Composable
private fun Stat(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
private fun DailyCard(state: HomeState, onDaily: (Int) -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    val allDone = state.dailies.isNotEmpty() && state.dailies.all { it.done }
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, if (allDone) extras.success else MaterialTheme.colorScheme.primary),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(s.dailyPuzzle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(state.dailyLabel, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                state.dailies.forEachIndexed { tier, d ->
                    val label = s.dailyTiers[tier] + if (d.done) ", " + s.solved else ""
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .pressable { onDaily(tier) }
                            .padding(8.dp)
                            .semantics(mergeDescendants = true) { contentDescription = label },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) { GridPreview(d.preview, label = s.dailyPreview) }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (d.done) Icon(Icons.Filled.CheckCircle, null, Modifier.size(14.dp), tint = extras.success)
                            Text(" " + s.dailyTiers[tier], style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (allDone) s.dailyAllDone else s.dailyTodo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WorldCard(w: WorldStatus, previousTitle: String?, onWorld: (String) -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .clip(RoundedCornerShape(16.dp))
            .pressable(enabled = w.unlocked) { onWorld(w.info.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${w.position}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (w.unlocked) ArcPalette[listOf(1, 3, 7, 2)[w.position % 4]] else extras.locked,
                )
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.worldSubtitle(w.info.id, w.info.subtitle), style = MaterialTheme.typography.titleMedium)
                    Text(s.worldTitle(w.info.id, w.info.title), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!w.unlocked) Icon(Icons.Filled.Lock, s.locked, tint = extras.locked)
                else Text("${w.solved}/${w.info.count}", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { if (w.info.count == 0) 0f else w.solved.toFloat() / w.info.count },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            if (!w.unlocked && previousTitle != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    s.unlockHint(Progression.WORLD_UNLOCK, w.position - 1),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConsoleCard(state: HomeState, onConsole: () -> Unit) {
    val s = LocalStrings.current
    Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(18.dp))
            .pressable(onClick = onConsole),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(ArcPalette[2]), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.SportsEsports, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.console, style = MaterialTheme.typography.titleLarge)
                Text(s.consoleTagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.size(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Star, null, tint = LocalArcExtras.current.star, modifier = Modifier.size(18.dp))
                Text("${state.consoleStars}/${state.consoleMaxStars}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SudokuCard(state: HomeState, onSudoku: () -> Unit) {
    val s = LocalStrings.current
    Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(18.dp))
            .pressable(onClick = onSudoku),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(ArcPalette[1]), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.GridOn, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.sudoku, style = MaterialTheme.typography.titleLarge)
                Text(s.sudokuTagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.size(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    if (state.sudokuDailyDone) Icons.Filled.CheckCircle else Icons.Outlined.Star, null,
                    tint = if (state.sudokuDailyDone) LocalArcExtras.current.success else LocalArcExtras.current.star,
                    modifier = Modifier.size(18.dp),
                )
                Text("${state.sudokuSolved}/${state.sudokuTotal}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RewardsCard(state: HomeState, onRewards: () -> Unit) {
    val s = LocalStrings.current
    Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(18.dp))
            .pressable(onClick = onRewards),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            LevelRow(state.level, state.xpInLevel, state.xpForNext)
            Spacer(Modifier.height(10.dp))
            if (state.showMeta) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill(s.missionsCount(state.missionsDone, 3), highlight = false)
                if (state.spinReady) Pill(s.spinReady, highlight = true)
                if (state.chests > 0) Pill(s.chestsReady(state.chests), highlight = true)
            }
        }
    }
}

@Composable
private fun Pill(text: String, highlight: Boolean) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
