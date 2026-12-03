package com.gumygam.arcabba.ui.rewards

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumygam.arcabba.core.Rewards
import com.gumygam.arcabba.core.SpinResult
import com.gumygam.arcabba.ui.components.reducedMotion
import com.gumygam.arcabba.ui.console.PhysicalLtr
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.theme.ArcPalette
import com.gumygam.arcabba.ui.theme.LocalArcExtras

data class MissionView(val id: String, val progress: Int, val target: Int, val reward: Int)
data class AchievementView(val id: String, val unlocked: Boolean, val secret: Boolean)

data class RewardsState(
    val coins: Int,
    val level: Int,
    val xpInLevel: Int,
    val xpForNext: Int,
    val spinReady: Boolean,
    val spinResult: SpinResult?,
    val chests: Int,
    val chestWinsLeft: Int,
    val chestPrize: Int?,
    val missions: List<MissionView>,
    val achievements: List<AchievementView>,
    /** Extra lines from the last spin/chest (achievements, level up). */
    val notes: List<String> = emptyList(),
)

/** Coin icon + amount, used on Home, in dialogs and here. */
@Composable
fun CoinChip(coins: Int, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Row(
        modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 5.dp).semantics(mergeDescendants = true) { contentDescription = s.coins(coins) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.MonetizationOn, null, Modifier.size(18.dp), tint = LocalArcExtras.current.star)
        Spacer(Modifier.width(5.dp))
        Text("$coins", style = MaterialTheme.typography.labelLarge)
    }
}

/** "+N coins" plus bonus lines, shown in the solved / cleared dialogs. */
@Composable
fun RewardLines(coins: Int, lines: List<String>) {
    if (coins <= 0 && lines.isEmpty()) return
    val s = LocalStrings.current
    // Count the coins up from zero (instant under reduced motion).
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val shown by animateIntAsState(if (started || reducedMotion()) coins else 0, tween(700), label = "coins")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (coins > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MonetizationOn, null, Modifier.size(20.dp), tint = LocalArcExtras.current.star)
                Spacer(Modifier.width(6.dp))
                Text(s.plusCoins(shown), style = MaterialTheme.typography.titleMedium)
            }
        }
        lines.forEach {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsScreen(state: RewardsState, onSpin: () -> Unit, onOpenChest: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.rewards) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = { CoinChip(state.coins, Modifier.padding(end = 12.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item { Panel { LevelRow(state.level, state.xpInLevel, state.xpForNext) } }
            item {
                Panel(s.dailySpin) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        SpinWheel(state.spinResult, Modifier.size(220.dp))
                        Spacer(Modifier.height(10.dp))
                        if (state.spinReady) {
                            Button(onClick = onSpin, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(48.dp).widthIn(min = 160.dp)) {
                                Text(s.spin, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            state.spinResult?.let { Text(s.spinWon(it.prize), style = MaterialTheme.typography.titleMedium, color = LocalArcExtras.current.success) }
                            Text(s.spinUsed, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Panel(s.chests) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Inventory2, null, Modifier.size(40.dp),
                            tint = if (state.chests > 0) ArcPalette[7] else LocalArcExtras.current.locked)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (state.chests > 0) Text(s.chestsReady(state.chests), style = MaterialTheme.typography.titleMedium)
                            state.chestPrize?.let { Text(s.chestWon(it), color = LocalArcExtras.current.success, style = MaterialTheme.typography.bodyMedium) }
                            Text(s.chestProgress(state.chestWinsLeft), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (state.chests > 0) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onOpenChest, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text(s.openChest, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            if (state.notes.isNotEmpty()) item {
                Column(Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
                    state.notes.forEach { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            item {
                Panel(s.missions) {
                    state.missions.forEach { MissionRow(it) }
                    Text(s.missionsBonus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp))
                }
            }
            item {
                Text(
                    s.achievements + " · " + state.achievements.count { it.unlocked } + "/" + state.achievements.size,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(top = 4.dp),
                )
            }
            items(state.achievements, key = { it.id }) { AchievementRow(it) }
        }
    }
}

@Composable
private fun Panel(title: String? = null, content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null) {
                Text(title.uppercase(LocalStrings.current.locale), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun LevelRow(level: Int, xpIn: Int, xpNeed: Int) {
    val s = LocalStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
            Text("$level", color = MaterialTheme.colorScheme.onPrimary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.playerLevel(level) + " · " + s.levelTitle(level), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (xpNeed <= 0) 0f else (xpIn / xpNeed.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(s.xpProgress(xpIn, xpNeed), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MissionRow(m: MissionView) {
    val s = LocalStrings.current
    val done = m.progress >= m.target
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked, null, Modifier.size(22.dp),
            tint = if (done) LocalArcExtras.current.success else MaterialTheme.colorScheme.outline,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(s.missionText(m.id), style = MaterialTheme.typography.bodyLarge)
            LinearProgressIndicator(
                progress = { m.progress / m.target.toFloat() },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text("${m.progress}/${m.target}", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Filled.MonetizationOn, null, Modifier.size(16.dp), tint = LocalArcExtras.current.star)
        Text(" ${m.reward}", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AchievementRow(a: AchievementView) {
    val s = LocalStrings.current
    val hidden = a.secret && !a.unlocked
    Row(
        Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(RoundedCornerShape(14.dp))
            .background(if (a.unlocked) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .padding(12.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (a.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock, null, Modifier.size(28.dp),
            tint = if (a.unlocked) LocalArcExtras.current.star else LocalArcExtras.current.locked,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (hidden) s.secretAchievement else s.achievementName(a.id), style = MaterialTheme.typography.titleMedium)
            Text(if (hidden) s.secretDesc else s.achievementDesc(a.id), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The prize wheel. Spins to the winning segment when [result] arrives; snaps under reduced motion. */
@Composable
fun SpinWheel(result: SpinResult?, modifier: Modifier = Modifier, size: Dp = 220.dp) {
    val prizes = Rewards.SPIN_PRIZES
    val seg = 360f / prizes.size
    val angle = remember { Animatable(0f) }
    val calm = reducedMotion()
    LaunchedEffect(result) {
        if (result != null) {
            val target = 360f * 5 - (result.segment + 0.5f) * seg
            if (calm) angle.snapTo(target) else angle.animateTo(target, tween(2600, easing = FastOutSlowInEasing))
        }
    }
    val measurer = rememberTextMeasurer()
    val colours = listOf(1, 2, 3, 6, 8, 7, 9, 4).map { ArcPalette[it] }
    val desc = LocalStrings.current.dailySpin
    PhysicalLtr {
        Canvas(modifier.semantics { contentDescription = desc }) {
            val r = this.size.minDimension / 2
            val centre = Offset(this.size.width / 2, this.size.height / 2)
            rotate(angle.value, centre) {
                prizes.forEachIndexed { i, prize ->
                    drawArc(colours[i], startAngle = -90f + i * seg, sweepAngle = seg, useCenter = true,
                        topLeft = Offset(centre.x - r, centre.y - r), size = Size(2 * r, 2 * r))
                    rotate((i + 0.5f) * seg, centre) {
                        val dark = i == 7 || i == 4
                        val layout = measurer.measure("$prize", TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace, color = if (dark) Color.Black else Color.White))
                        drawText(layout, topLeft = Offset(centre.x - layout.size.width / 2f, centre.y - r * 0.82f))
                    }
                }
                drawCircle(Color.Black.copy(alpha = 0.35f), r, centre, style = Stroke(r * 0.04f))
            }
            drawCircle(Color(0xFF16181F), r * 0.16f, centre)
            drawCircle(Color.White, r * 0.16f, centre, style = Stroke(r * 0.03f))
            val p = Path().apply { // pointer at the top
                moveTo(centre.x - r * 0.1f, centre.y - r * 1.04f); lineTo(centre.x + r * 0.1f, centre.y - r * 1.04f)
                lineTo(centre.x, centre.y - r * 0.84f); close()
            }
            drawPath(p, Color.White)
            drawPath(p, Color.Black, style = Stroke(r * 0.02f))
        }
    }
}
