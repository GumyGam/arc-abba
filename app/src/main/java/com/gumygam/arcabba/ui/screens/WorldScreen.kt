package com.gumygam.arcabba.ui.screens

import com.gumygam.arcabba.ui.i18n.LocalStrings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.core.Progression
import com.gumygam.arcabba.core.PuzzleRecord
import com.gumygam.arcabba.ui.components.Stars
import com.gumygam.arcabba.ui.theme.LocalArcExtras

data class WorldState(
    val id: String,
    val title: String,
    val subtitle: String,
    val records: List<PuzzleRecord>,
) {
    val flags get() = records.map { it.solved }
    val firstOpen get() = flags.indices.firstOrNull { !flags[it] && Progression.unlocked(flags, it) } ?: 0
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldScreen(state: WorldState, onBack: () -> Unit, onPuzzle: (Int) -> Unit) {
    val s = LocalStrings.current
    val grid = rememberLazyGridState(initialFirstVisibleItemIndex = (state.firstOpen - 8).coerceAtLeast(0))
    val flags = state.flags
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(s.worldSubtitle(state.id, state.subtitle), style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.worldProgress(s.worldTitle(state.id, state.title), flags.count { it }, flags.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
            itemsIndexed(state.records) { i, rec ->
                LevelTile(i, rec, Progression.unlocked(flags, i), i == state.firstOpen) { onPuzzle(i) }
            }
        }
    }
}

@Composable
private fun LevelTile(index: Int, rec: PuzzleRecord, open: Boolean, current: Boolean, onClick: () -> Unit) {
    val s = LocalStrings.current
    val extras = LocalArcExtras.current
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        rec.solved -> MaterialTheme.colorScheme.surfaceVariant
        open -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.background
    }
    val border = when {
        current -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        rec.solved -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        open -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val status = when {
        rec.solved -> s.tileSolved(rec.stars)
        rec.failedOnce && open -> s.tileFailed
        open -> s.tileOpen
        else -> s.tileLocked
    }
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(bg)
            .border(border, shape)
            .clickable(enabled = open, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = s.tile(index + 1, status) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!open) {
                Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = extras.locked)
            } else {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (rec.failedOnce && !rec.solved) extras.danger else MaterialTheme.colorScheme.onSurface,
                )
                if (rec.solved) Stars(rec.stars, 11.dp)
                else if (rec.failedOnce) Icon(Icons.Filled.Close, null, Modifier.size(12.dp), tint = extras.danger)
            }
        }
    }
}
