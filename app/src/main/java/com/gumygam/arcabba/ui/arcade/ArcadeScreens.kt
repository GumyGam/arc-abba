package com.gumygam.arcabba.ui.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.core.arcade.BgGame
import com.gumygam.arcabba.core.arcade.Cosmetics
import com.gumygam.arcabba.core.arcade.DiveGear
import com.gumygam.arcabba.core.arcade.Species
import com.gumygam.arcabba.ui.components.Mood
import com.gumygam.arcabba.ui.components.Abba
import com.gumygam.arcabba.ui.components.pressable
import com.gumygam.arcabba.ui.fx.Backdrop
import com.gumygam.arcabba.ui.fx.Gold
import com.gumygam.arcabba.ui.fx.GoldLight
import com.gumygam.arcabba.ui.fx.JuicyButton
import com.gumygam.arcabba.ui.fx.countUp
import com.gumygam.arcabba.ui.fx.drawCoin
import com.gumygam.arcabba.ui.fx.drawRays
import com.gumygam.arcabba.ui.fx.loop
import com.gumygam.arcabba.ui.fx.popIn
import com.gumygam.arcabba.ui.fx.shine
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.rewards.CoinChip
import kotlin.math.abs
import kotlin.math.sin

private val Panel = Color(0xCC161A2E)
private val PanelLine = Color(0x33FFFFFF)

@Composable
fun ArcadeTopBar(title: String, coins: Int?, onBack: () -> Unit, extra: @Composable RowScope.() -> Unit = {}) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back, tint = Color.White) }
        Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        extra()
        if (coins != null) CoinChip(coins, Modifier.padding(end = 12.dp))
    }
}

// ================================================================ hub

data class ArcadeHubState(val coins: Int, val diveStat: String, val runnerStat: String, val bgStat: String, val collectionStat: String)

private fun DrawScope.divePreview(t: Float) {
    drawRect(Brush.verticalGradient(listOf(waterColor(4f), waterColor(60f))))
    for (k in 0..2) {
        val x0 = size.width * (0.15f + k * 0.3f) + sin(t * 6.28f + k) * 10f
        drawPath(Path().apply { moveTo(x0, 0f); lineTo(x0 + size.width * 0.1f, 0f); lineTo(x0 - size.width * 0.08f, size.height); lineTo(x0 - size.width * 0.25f, size.height); close() }, Color.White.copy(alpha = 0.07f))
    }
    val sp = listOf("clownfish", "bluetang", "angelfish", "parrotfish").map { Species.get(it) }
    sp.forEachIndexed { i, f ->
        val dir = if (i % 2 == 0) 1 else -1
        val p = ((t * (1.2f + i * 0.35f) + i * 0.27f) % 1f)
        val x = if (dir == 1) p * (size.width + 80f) - 40f else size.width + 40f - p * (size.width + 80f)
        drawFish(f, Offset(x, size.height * (0.2f + i * 0.19f) + sin(t * 20f + i) * 5f), size.height * 0.26f, dir, t * 40f + i)
    }
    drawDiver(Offset(size.width * 0.5f, size.height * 0.55f + sin(t * 12.56f) * size.height * 0.05f), size.height * 0.42f, 1, sin(t * 12.56f) * 8f, t * 40f, Color(0xFFFF851B))
}

private fun DrawScope.runnerPreview(t: Float) {
    val (sky, accent) = runnerTheme(1)
    val beat = (t * 16f) % 1f
    val pulse = (1f - beat) * (1f - beat)
    drawRect(Brush.verticalGradient(listOf(lerp(sky, accent, 0.12f + 0.1f * pulse), lerp(sky, Color.Black, 0.5f))))
    val g = size.height * 0.78f
    val tile = size.height * 0.2f
    for (i in 0..14) {
        val seed = abs(sin(i * 12.9898f) * 43758.547f) % 1f
        val h = tile * (0.8f + seed * 2.4f) * (0.85f + 0.15f * pulse)
        drawRect(lerp(sky, accent, 0.3f).copy(alpha = 0.8f), Offset(i * tile * 0.9f, g - h), Size(tile * 0.7f, h))
    }
    drawRect(lerp(sky, Color.Black, 0.6f), Offset(0f, g), Size(size.width, size.height - g))
    drawRect(accent, Offset(0f, g), Size(size.width, tile * 0.08f))
    val scroll = (t * 16f * 4f) % 8f
    for (k in 0..3) {
        val x = size.width * 0.3f + (k * 8f - scroll + 2f) * tile
        drawPath(Path().apply { moveTo(x, g); lineTo(x + tile * 0.3f, g - tile * 0.8f); lineTo(x + tile * 0.6f, g); close() }, Color(0xFFFF3B6B))
    }
    val phase = ((scroll + 2f) % 8f) / 4f // jump over each shard
    val y = if (phase < 1f) 4f * phase * (1f - phase) * tile * 2.1f else 0f
    drawHero(Offset(size.width * 0.3f, g - tile * 0.42f - y), tile * 0.42f, Color(0xFF7FDBFF), t * 4000f, if (phase < 1f) (1f - 2f * phase) * 0.6f else -0.1f * pulse)
}

private fun DrawScope.bgPreview(t: Float) {
    val th = boardTheme("board_classic")
    drawRect(th.felt)
    val w = size.width / 8f
    for (i in 0 until 8) {
        val c = if (i % 2 == 0) th.pointA else th.pointB
        drawPath(Path().apply { moveTo(i * w + w * 0.06f, 0f); lineTo(i * w + w * 0.94f, 0f); lineTo(i * w + w / 2, size.height * 0.62f); close() }, c)
    }
    val r = w * 0.4f
    for ((i, n, side) in listOf(Triple(0, 3, 0), Triple(2, 2, 1), Triple(5, 3, 0), Triple(7, 2, 1))) for (k in 0 until n) {
        val c = Offset(i * w + w / 2, r + k * 2 * r)
        val face = if (side == 0) th.light else th.dark
        drawCircle(Color.Black.copy(alpha = 0.3f), r, c + Offset(r * 0.1f, r * 0.15f)); drawCircle(lerp(face, Color.Black, 0.3f), r, c); drawCircle(face, r * 0.86f, c - Offset(0f, r * 0.06f))
    }
    val hop = abs(sin(t * 25f)) * size.height * 0.12f
    drawDie(Offset(size.width * 0.42f, size.height * 0.78f - hop), size.height * 0.26f, 1 + ((t * 40f).toInt() % 6), diceTheme("dice_ivory"), tilt = -8f)
    drawDie(Offset(size.width * 0.6f, size.height * 0.8f - hop * 0.6f), size.height * 0.26f, 1 + ((t * 40f).toInt() * 5 % 6), diceTheme("dice_ruby"), tilt = 10f)
}

@Composable
private fun GameCard(index: Int, title: String, tagline: String, stat: String, accent: Color, preview: DrawScope.(Float) -> Unit, onClick: () -> Unit) {
    val t by loop(24_000)
    Column(
        Modifier.fillMaxWidth().widthIn(max = 560.dp).popIn(index * 90).clip(RoundedCornerShape(22.dp)).background(Panel)
            .border(BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)), RoundedCornerShape(22.dp)).pressable(onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) { preview(t) }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(tagline, color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodySmall)
                Text(stat, color = accent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(48.dp).clip(CircleShape).background(accent).shine(), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color(0xFF10131C), modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
fun ArcadeHubScreen(state: ArcadeHubState, onDive: () -> Unit, onRunner: () -> Unit, onBackgammon: () -> Unit, onCollection: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    Box(Modifier.fillMaxSize()) {
        Backdrop()
        Column(Modifier.fillMaxSize()) {
            ArcadeTopBar(s.arcade, state.coins, onBack)
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item { GameCard(0, s.diveName, s.diveTagline, state.diveStat, Color(0xFF35C9F2), { divePreview(it) }, onDive) }
                item { GameCard(1, s.runnerName, s.runnerTagline, state.runnerStat, Color(0xFFF012BE), { runnerPreview(it) }, onRunner) }
                item { GameCard(2, s.bgName, s.bgTagline, state.bgStat, Color(0xFFFFC928), { bgPreview(it) }, onBackgammon) }
                item {
                    Row(
                        Modifier.fillMaxWidth().widthIn(max = 560.dp).popIn(270).clip(RoundedCornerShape(18.dp)).background(Panel)
                            .border(BorderStroke(1.dp, PanelLine), RoundedCornerShape(18.dp)).pressable(onClick = onCollection).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Canvas(Modifier.size(46.dp)) { drawHero(center, size.minDimension * 0.4f, Color(0xFFF012BE), 20f) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.collection, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(s.collectionTagline, color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(state.collectionStat, color = Gold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

// ================================================================ result card (shared)

/** The big end-of-game card: rays, a headline, what was won and one or two buttons. */
@Composable
fun ResultOverlay(
    title: String, subtitle: String?, coins: Int, lines: List<String>, primary: String, onPrimary: () -> Unit,
    secondary: String?, onSecondary: () -> Unit, win: Boolean = true, top: @Composable () -> Unit,
) {
    val s = LocalStrings.current
    val turn by loop(14_000)
    Box(Modifier.fillMaxSize().background(Color(0xB3050810)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(22.dp).widthIn(max = 440.dp).popIn().clip(RoundedCornerShape(26.dp)).background(Color(0xFF191E36))
                .border(BorderStroke(2.dp, if (win) Gold else Color(0xFF5B6478)), RoundedCornerShape(26.dp)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (win) Canvas(Modifier.size(150.dp)) { drawRays(center, size.minDimension / 2, GoldLight.copy(alpha = 0.5f), turn * 360f) }
                top()
            }
            Text(title, color = if (win) Gold else Color.White, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (subtitle != null) Text(subtitle, color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            if (coins > 0) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.popIn(350)) {
                Canvas(Modifier.size(22.dp)) { drawCoin(center, size.minDimension / 2) }
                Spacer(Modifier.width(6.dp))
                Text(s.plusCoins(countUp(coins)), color = Gold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            lines.forEachIndexed { i, l -> Text(l, color = Color(0xFF9FE8FF), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.popIn(500 + i * 120)) }
            Spacer(Modifier.height(4.dp))
            JuicyButton(primary, onPrimary, Modifier.fillMaxWidth(), color = Gold, onColor = Color(0xFF241A00), glow = true)
            if (secondary != null) JuicyButton(secondary, onSecondary, Modifier.fillMaxWidth(), color = Color(0xFF39415E), onColor = Color.White, height = 44.dp)
        }
    }
}

// ================================================================ Reef Dive

data class DiveHubState(val pearls: Int, val gear: Map<String, Int>, val book: Map<String, Int>, val bestDepth: Int, val dives: Int, val suit: String, val coins: Int)

@Composable
fun DiveHubScreen(state: DiveHubState, onDive: () -> Unit, onUpgrade: (String) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    var tab by remember { mutableIntStateOf(0) }
    val t by loop(24_000)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(waterColor(8f), waterColor(120f))))) {
        Column(Modifier.fillMaxSize()) {
            ArcadeTopBar(s.diveName, null, onBack) {
                Text("◆ ${countUp(state.pearls)}", color = Gold, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(end = 14.dp).semantics { contentDescription = s.pearls(state.pearls) })
            }
            LazyVerticalGrid(
                GridCells.Fixed(3), Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(span = { GridItemSpan(3) }) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                            val sp = listOf("clownfish", "butterfly", "tuna").map { Species.get(it) }
                            sp.forEachIndexed { i, f ->
                                val p = ((t * (1.4f + i * 0.5f) + i * 0.3f) % 1f)
                                val dir = if (i % 2 == 0) 1 else -1
                                val x = if (dir == 1) p * (size.width + 120f) - 60f else size.width + 60f - p * (size.width + 120f)
                                drawFish(f, Offset(x, size.height * (0.2f + i * 0.28f)), size.height * 0.2f * f.size.coerceAtMost(1.4f), dir, t * 40f)
                            }
                            drawDiver(Offset(size.width / 2, size.height * 0.5f + sin(t * 12.56f) * 8f), size.height * 0.5f, 1, sin(t * 12.56f) * 6f, t * 40f, suitColor(state.suit))
                        }
                        Text(s.diveStats(state.bestDepth, state.dives), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(10.dp))
                        JuicyButton(s.diveStart, onDive, Modifier.fillMaxWidth().widthIn(max = 360.dp), color = Color(0xFFFFDC00), onColor = Color(0xFF241A00), height = 58.dp, glow = true)
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0x55000000)).padding(4.dp)) {
                            listOf(s.gear, s.fishBook + " " + state.book.keys.count { it != "golden" } + "/" + Species.BOOK.size).forEachIndexed { i, label ->
                                Text(
                                    label, color = if (tab == i) Color(0xFF10131C) else Color.White, style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (tab == i) Color.White else Color.Transparent)
                                        .clickable(role = Role.Tab) { tab = i }.padding(horizontal = 18.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }
                if (tab == 0) items(DiveGear.IDS, span = { GridItemSpan(3) }) { id ->
                    val lvl = state.gear[id] ?: 0
                    val cost = DiveGear.cost(lvl)
                    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.gearName(id), color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(s.gearDesc(id), color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(DiveGear.MAX) { i -> Box(Modifier.size(width = 26.dp, height = 8.dp).clip(RoundedCornerShape(4.dp)).background(if (i < lvl) Color(0xFF35C9F2) else Color(0x33FFFFFF))) }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        if (cost == null) Text(s.maxed, color = Gold, style = MaterialTheme.typography.labelLarge)
                        else JuicyButton("◆ $cost", { onUpgrade(id) }, enabled = state.pearls >= cost, color = Color(0xFF35C9F2), onColor = Color(0xFF06222C), height = 42.dp)
                    }
                } else {
                    items(Species.BOOK + Species.get("golden")) { sp ->
                        val n = state.book[sp.id] ?: 0
                        val secret = sp.id == "golden" && n == 0
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).background(Panel).border(BorderStroke(1.dp, if (n > 0) Color(0x6635C9F2) else PanelLine), RoundedCornerShape(16.dp)).padding(8.dp)
                                .semantics(mergeDescendants = true) {},
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Canvas(Modifier.fillMaxWidth().aspectRatio(1.5f)) {
                                if (!secret) drawFish(sp, center, size.width * 0.8f, 1, if (n > 0) t * 60f else 0f, silhouette = n == 0)
                            }
                            Text(if (n > 0) s.fishName(sp.id) else s.unknownFish, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Text(if (n > 0) "×$n · ◆${sp.value}" else s.depthRange(sp.minDepth.toInt(), sp.maxDepth.toInt()).takeIf { !secret } ?: "", color = Color(0xFFB9C0D4), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** The fish brought home, as a row of little pictures with counts. */
@Composable
fun CatchRow(fish: List<String>) {
    val groups = fish.groupingBy { it }.eachCount().toList().sortedByDescending { Species.get(it.first).value }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        groups.take(6).forEachIndexed { i, (id, n) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.popIn(150 + i * 110)) {
                Canvas(Modifier.size(width = 50.dp, height = 36.dp)) { drawFish(Species.get(id), center, size.width * 0.9f, 1, 0f) }
                Text("×$n", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// ================================================================ Beat Hop

data class RunnerLevelView(val index: Int, val bpm: Int, val best: Int, val gems: Int, val unlocked: Boolean)

@Composable
fun RunnerSelectScreen(levels: List<RunnerLevelView>, hero: String, coins: Int, onPlay: (Int) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val t by loop(8_000)
    Box(Modifier.fillMaxSize()) {
        Backdrop(top = Color(0xFF2B1B6B), bottom = Color(0xFF0B0D17))
        Column(Modifier.fillMaxSize()) {
            ArcadeTopBar(s.runnerName, coins, onBack)
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Canvas(Modifier.size(84.dp)) {
                        val hop = abs(sin(t * 25f)) * size.height * 0.25f
                        drawHero(Offset(center.x, size.height * 0.7f - hop), size.minDimension * 0.26f, heroColor(hero, t * 8f), t * 2000f, (0.5f - abs(sin(t * 25f))) * 0.5f)
                    }
                }
                itemsIndexed(levels) { i, lv ->
                    val (sky, accent) = runnerTheme(lv.index)
                    Row(
                        Modifier.fillMaxWidth().widthIn(max = 560.dp).popIn(i * 50).clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(lerp(sky, Color.Black, 0.2f), lerp(sky, accent, 0.25f))))
                            .border(BorderStroke(1.5.dp, if (lv.best >= 100) Gold else accent.copy(alpha = 0.5f)), RoundedCornerShape(18.dp))
                            .pressable(enabled = lv.unlocked) { onPlay(lv.index) }.padding(14.dp)
                            .semantics(mergeDescendants = true) { contentDescription = s.runnerLevelDesc(lv.index + 1, lv.best, lv.unlocked) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(if (lv.unlocked) accent else Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                            if (lv.unlocked) Text("${lv.index + 1}", color = Color(0xFF10131C), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            else Icon(Icons.Filled.Lock, null, tint = Color.White.copy(alpha = 0.6f))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.runnerLevelName(lv.index), color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(s.bpm(lv.bpm), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x55000000))) {
                                Box(Modifier.fillMaxWidth(lv.best / 100f).height(7.dp).clip(RoundedCornerShape(4.dp)).background(if (lv.best >= 100) Gold else accent))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${lv.best}%", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            Canvas(Modifier.size(width = 44.dp, height = 14.dp)) {
                                for (k in 0..2) {
                                    val c = Offset(size.height / 2 + k * size.height * 1.05f, size.height / 2)
                                    drawPath(Path().apply { moveTo(c.x, c.y - size.height * 0.48f); lineTo(c.x + size.height * 0.36f, c.y); lineTo(c.x, c.y + size.height * 0.48f); lineTo(c.x - size.height * 0.36f, c.y); close() },
                                        if (lv.gems and (1 shl k) != 0) Gold else Color(0x55FFFFFF))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================================================================ Backgammon

@Composable
fun BackgammonMenuScreen(wins: Map<String, Int>, games: Int, boardId: String, coins: Int, onMode: (String) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    Box(Modifier.fillMaxSize()) {
        Backdrop(top = Color(0xFF3B2412), bottom = Color(0xFF0E0A07), dots = 14)
        Column(Modifier.fillMaxSize()) {
            ArcadeTopBar(s.bgName, coins, onBack)
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item { BoardPreview(boardId, Modifier.widthIn(max = 250.dp).popIn()) }
                itemsIndexed(listOf("easy", "medium", "hard", "friend")) { i, mode ->
                    val color = listOf(Color(0xFF5EF0A0), Color(0xFFFFDC00), Color(0xFFFF6B5E), Color(0xFF7FDBFF))[i]
                    Row(
                        Modifier.fillMaxWidth().widthIn(max = 460.dp).popIn(80 + i * 70).clip(RoundedCornerShape(18.dp)).background(Panel)
                            .border(BorderStroke(1.5.dp, color.copy(alpha = 0.6f)), RoundedCornerShape(18.dp)).pressable { onMode(mode) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.bgMode(mode), color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(s.bgModeDesc(mode), color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(s.winsCount(wins[mode] ?: 0), color = color, style = MaterialTheme.typography.labelMedium)
                    }
                }
                item {
                    Text(s.bgRules, color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.widthIn(max = 460.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x55000000)).padding(12.dp))
                }
            }
        }
    }
}

data class BackgammonState(
    val game: BgGame, val topName: String, val bottomName: String, val boardId: String, val diceId: String,
    val selected: Int?, val targets: Set<Int>, val movable: Set<Int>, val flight: Flight?, val rollTick: Int,
    val canRoll: Boolean, val canDone: Boolean, val canUndo: Boolean, val message: String?, val thinking: Boolean,
)

@Composable
private fun PlayerStrip(name: String, pips: Int, off: Int, active: Boolean, light: Boolean, thinking: Boolean) {
    val s = LocalStrings.current
    val t by loop(900, reverse = true)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (active) Color(0xFF2A3157) else Color(0x66000000))
            .border(BorderStroke(1.5.dp, if (active) Gold.copy(alpha = 0.5f + 0.5f * t) else Color.Transparent), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(if (light) Color(0xFFFBF3DC) else Color(0xFF2B2420)).border(BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)), CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(name + if (thinking) " …" else "", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(s.pips(pips), color = Color(0xFFB9C0D4), style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(12.dp))
        Text(s.offCount(off), color = Gold, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun BackgammonScreen(state: BackgammonState, onTap: (Int) -> Unit, onRoll: () -> Unit, onDone: () -> Unit, onUndo: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val g = state.game
    Box(Modifier.fillMaxSize()) {
        Backdrop(top = Color(0xFF2A1A0E), bottom = Color(0xFF0B0806), dots = 10)
        Column(Modifier.fillMaxSize().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            ArcadeTopBar(s.bgName, null, onBack)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp).widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                PlayerStrip(state.topName, g.board.pips(1), g.board.off[1], g.turn == 1 && g.winner == null, light = false, thinking = state.thinking)
                BackgammonBoard(g, state.boardId, state.diceId, state.selected, state.targets, state.movable, state.flight, state.rollTick, onTap)
                PlayerStrip(state.bottomName, g.board.pips(0), g.board.off[0], g.turn == 0 && g.winner == null, light = true, thinking = false)
                Text(state.message ?: " ", color = Color(0xFFFFE08A), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    JuicyButton(s.undo, onUndo, Modifier.weight(1f), enabled = state.canUndo, color = Color(0xFF39415E), onColor = Color.White, icon = Icons.AutoMirrored.Filled.Undo)
                    if (state.canDone || (g.rolled && g.turn == 0) || (g.rolled && !state.thinking && state.movable.isNotEmpty()))
                        JuicyButton(s.doneWord, onDone, Modifier.weight(1.4f), enabled = state.canDone, color = Color(0xFF5EF0A0), onColor = Color(0xFF05301A), icon = Icons.Filled.Check, glow = state.canDone)
                    else JuicyButton(s.rollDice, onRoll, Modifier.weight(1.4f), enabled = state.canRoll, color = Gold, onColor = Color(0xFF241A00), icon = Icons.Filled.Casino, glow = state.canRoll)
                }
            }
        }
    }
}

// ================================================================ Collection

data class CosmeticView(val id: String, val slot: String, val price: Int, val owned: Boolean, val equipped: Boolean, val lockedBy: String?)
data class CollectionState(val coins: Int, val items: List<CosmeticView>)

@Composable
fun CollectionScreen(state: CollectionState, onBuy: (String) -> Unit, onEquip: (String) -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val t by loop(10_000)
    Box(Modifier.fillMaxSize()) {
        Backdrop(top = Color(0xFF3B1458), bottom = Color(0xFF0B0D17))
        Column(Modifier.fillMaxSize()) {
            ArcadeTopBar(s.collection, state.coins, onBack)
            LazyVerticalGrid(
                GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (slot in Cosmetics.SLOTS) {
                    item(span = { GridItemSpan(2) }) { Text(s.slotName(slot), color = Gold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                    items(state.items.filter { it.slot == slot }, key = { it.id }) { c ->
                        Column(
                            Modifier.clip(RoundedCornerShape(18.dp)).background(Panel)
                                .border(BorderStroke(if (c.equipped) 2.dp else 1.dp, if (c.equipped) Gold else PanelLine), RoundedCornerShape(18.dp)).padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.Center) {
                                when (slot) {
                                    Cosmetics.BOARD -> BoardPreview(c.id, Modifier.width(92.dp))
                                    else -> Canvas(Modifier.size(78.dp)) {
                                        when (slot) {
                                            Cosmetics.HERO -> drawHero(center, size.minDimension * 0.34f, heroColor(c.id, t * 10f), t * 1500f, sin(t * 40f) * 0.15f)
                                            Cosmetics.SUIT -> drawDiver(center, size.minDimension * 0.62f, 1, sin(t * 25f) * 6f, t * 30f, suitColor(c.id))
                                            else -> { drawDie(center - Offset(size.width * 0.17f, 0f), size.minDimension * 0.42f, 5, diceTheme(c.id), tilt = -8f); drawDie(center + Offset(size.width * 0.2f, size.height * 0.06f), size.minDimension * 0.42f, 6, diceTheme(c.id), tilt = 9f) }
                                        }
                                    }
                                }
                                if (!c.owned) Box(Modifier.matchParentSize().background(Color(0x66000000), RoundedCornerShape(12.dp)))
                            }
                            Text(s.cosmeticName(c.id), color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            when {
                                c.equipped -> Text(s.inUse, color = Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 13.dp))
                                c.owned -> JuicyButton(s.useIt, { onEquip(c.id) }, Modifier.fillMaxWidth(), color = Color(0xFF5EF0A0), onColor = Color(0xFF05301A), height = 40.dp)
                                c.lockedBy != null -> Text(c.lockedBy, color = Color(0xFFB9C0D4), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                                else -> JuicyButton("${c.price}", { onBuy(c.id) }, Modifier.fillMaxWidth(), enabled = state.coins >= c.price, color = Gold, onColor = Color(0xFF241A00), height = 40.dp, icon = Icons.Filled.Lock)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The mascot celebrating, for result cards. */
@Composable
fun HappyAbba() = Abba(Mood.HAPPY, 72.dp)

/** The Arcade's door on the Home screen: three live game scenes side by side. */
@Composable
fun ArcadeBanner(onClick: () -> Unit) {
    val s = LocalStrings.current
    val t by loop(24_000)
    Column(
        Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF161A2E))
            .border(BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(Color(0xFF35C9F2), Color(0xFFF012BE), Gold))), RoundedCornerShape(20.dp))
            .pressable(onClick = onClick),
    ) {
        Row(Modifier.fillMaxWidth().height(86.dp)) {
            Canvas(Modifier.weight(1f).height(86.dp).clip(RoundedCornerShape(topStart = 20.dp))) { divePreview(t) }
            Canvas(Modifier.weight(1f).height(86.dp)) { runnerPreview(t) }
            Canvas(Modifier.weight(1f).height(86.dp).clip(RoundedCornerShape(topEnd = 20.dp))) { bgPreview(t) }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.arcade, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(s.arcadeTagline, color = Color(0xFFB9C0D4), style = MaterialTheme.typography.bodySmall)
            }
            Box(Modifier.size(44.dp).clip(CircleShape).background(Gold).shine(), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color(0xFF10131C), modifier = Modifier.size(28.dp))
            }
        }
    }
}
