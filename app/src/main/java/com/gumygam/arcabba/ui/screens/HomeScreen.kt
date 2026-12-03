package com.gumygam.arcabba.ui.screens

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

data class HomeState(
    val totalSolved: Int,
    val totalPuzzles: Int,
    val totalStars: Int,
    val streak: Int,
    val bestStreak: Int,
    val dailyLabel: String,
    val dailyPreview: Grid,
    val dailyDone: Boolean,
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
)

@Composable
fun HomeScreen(
    state: HomeState,
    onDaily: () -> Unit,
    onContinue: () -> Unit,
    onWorld: (String) -> Unit,
    onSettings: () -> Unit,
    onConsole: () -> Unit = {},
    onRewards: () -> Unit = {},
) {
    val s = LocalStrings.current
    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { Header(onSettings, state.coins, onRewards) }
        item { StatsRow(state) }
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
        item { RewardsCard(state, onRewards) }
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
private fun Header(onSettings: () -> Unit, coins: Int, onRewards: () -> Unit) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), verticalAlignment = Alignment.CenterVertically) {
        Logo()
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text("ARC-Abba", style = MaterialTheme.typography.displaySmall)
            Text(
                s.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        CoinChip(coins, Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onRewards))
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
private fun StatsRow(state: HomeState) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stat(Icons.Filled.CheckCircle, "${state.totalSolved}", s.solvedOf(state.totalPuzzles), Modifier.weight(1f))
        Stat(Icons.Outlined.Star, "${state.totalStars}", s.stars, Modifier.weight(1f))
        Stat(Icons.Outlined.LocalFireDepartment, "${state.streak}", s.streakLabel(state.bestStreak), Modifier.weight(1f))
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
private fun DailyCard(state: HomeState, onDaily: () -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    OutlinedCard(
        onClick = onDaily,
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, if (state.dailyDone) extras.success else MaterialTheme.colorScheme.primary),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.dailyPuzzle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(state.dailyLabel, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.dailyDone) s.dailyDone else s.dailyTodo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.size(12.dp))
            Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                GridPreview(state.dailyPreview, label = s.dailyPreview)
            }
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
            .clickable(enabled = w.unlocked, role = Role.Button) { onWorld(w.info.id) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${w.position + 1}",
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
                    s.unlockHint(Progression.WORLD_UNLOCK, w.position),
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
            .clickable(role = Role.Button, onClick = onConsole),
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
private fun RewardsCard(state: HomeState, onRewards: () -> Unit) {
    val s = LocalStrings.current
    Card(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onRewards),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            LevelRow(state.level, state.xpInLevel, state.xpForNext)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
