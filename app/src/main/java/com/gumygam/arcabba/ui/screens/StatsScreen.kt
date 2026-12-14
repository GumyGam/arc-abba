package com.gumygam.arcabba.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.ui.i18n.LocalStrings

data class WorldStat(val id: String, val title: String, val subtitle: String, val solved: Int, val count: Int)

data class StatsState(
    val solved: Int,
    val total: Int,
    val stars: Int,
    val threeStar: Int,
    val thisMonth: Int,
    val streak: Int,
    val bestStreak: Int,
    val freezes: Int,
    val consoleCleared: Int,
    val consoleTotal: Int,
    val worlds: List<WorldStat>,
    /** Puzzles first solved on each of the last 35 days, oldest first. */
    val days: List<Int>,
    val sudokuSolved: Int = 0,
    val sudokuDaily: Int = 0,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(state: StatsState, onShare: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.stats) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = { IconButton(onClick = onShare) { Icon(Icons.Filled.Share, s.share) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.fillMaxWidth().widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.statThisMonth(state.thisMonth), style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("${state.solved}/${state.total}", s.statSolved, Modifier.weight(1f))
                    Tile("${state.stars}", s.stars, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("${state.threeStar}", s.statFirstTry, Modifier.weight(1f))
                    Tile("${state.consoleCleared}/${state.consoleTotal}", s.statConsole, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("${state.sudokuSolved}", s.sudokuSolved, Modifier.weight(1f))
                    Tile("${state.sudokuDaily}", s.dailySudoku, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("${state.streak}", s.statStreak, Modifier.weight(1f))
                    Tile("${state.bestStreak}", s.statBestStreak + if (state.freezes > 0) "\n❄ " + s.freezes(state.freezes) else "", Modifier.weight(1f))
                }
                Text(s.statLastWeeks.uppercase(s.locale), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp))
                val max = (state.days.maxOrNull() ?: 0).coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.semantics { contentDescription = s.statLastWeeks }) {
                    state.days.chunked(7).forEach { week ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            week.forEach { n ->
                                Box(
                                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(
                                        if (n == 0) MaterialTheme.colorScheme.surfaceVariant
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f + 0.65f * n / max),
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) { if (n > 0) Text("$n", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary) }
                            }
                        }
                    }
                }
                Text(s.worlds.uppercase(s.locale), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp))
                state.worlds.forEach { w ->
                    Column {
                        Row {
                            Text(s.worldSubtitle(w.id, w.subtitle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text("${w.solved}/${w.count}", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { if (w.count == 0) 0f else w.solved / w.count.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun Tile(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
