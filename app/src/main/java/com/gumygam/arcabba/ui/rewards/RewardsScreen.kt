package com.gumygam.arcabba.ui.rewards

import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import com.gumygam.arcabba.ui.fx.JuicyButton
import com.gumygam.arcabba.ui.fx.popIn
import com.gumygam.arcabba.ui.fx.pulse
import com.gumygam.arcabba.ui.fx.shine
import com.gumygam.arcabba.ui.fx.drawRays
import com.gumygam.arcabba.ui.arcade.drawChest
import kotlinx.coroutines.delay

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
    /** Counts chest openings, so the same prize twice still replays the animation. */
    val chestTick: Int = 0,
    /** Daily gift track: which of the 7 gifts is next (or was taken today), and whether it can be claimed. */
    val giftIndex: Int = 0,
    val giftReady: Boolean = false,
    val giftPrize: Int? = null,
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
        Text("${com.gumygam.arcabba.ui.fx.countUp(coins)}", style = MaterialTheme.typography.labelLarge)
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
fun RewardsScreen(
    state: RewardsState, onSpin: () -> Unit, onOpenChest: () -> Unit, onBack: () -> Unit,
    onGift: () -> Unit = {}, onCue: (com.gumygam.arcabba.feedback.Cue) -> Unit = {},
) {
    val s = LocalStrings.current
    val fx = com.gumygam.arcabba.ui.fx.LocalFx.current
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    var wheelAt by remember { mutableStateOf(Offset.Zero) }
    var chestAt by remember { mutableStateOf(Offset.Zero) }
    var giftAt by remember { mutableStateOf(Offset.Zero) }
    var settled by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.rewards) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, s.back) } },
                actions = { CoinChip(state.coins, Modifier.padding(end = 12.dp).onGloballyPositioned { fx.coinTarget = it.boundsInRoot().center }) },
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
                Panel(s.dailyGift) {
                    Row(Modifier.fillMaxWidth().onGloballyPositioned { giftAt = it.boundsInRoot().center }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        com.gumygam.arcabba.core.arcade.Arcade.GIFTS.forEachIndexed { i, coins ->
                            val taken = i < state.giftIndex || (i == state.giftIndex && !state.giftReady)
                            val current = i == state.giftIndex && state.giftReady
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (current) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .then(if (current) Modifier.pulse(amount = 0.06f) else Modifier).padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Canvas(Modifier.size(26.dp)) {
                                    if (taken) { drawCircle(Color(0xFF2ECC40), size.minDimension * 0.42f); drawPath(Path().apply { moveTo(size.width * 0.3f, size.height * 0.52f); lineTo(size.width * 0.45f, size.height * 0.66f); lineTo(size.width * 0.72f, size.height * 0.36f) }, Color.White, style = Stroke(size.width * 0.1f, cap = androidx.compose.ui.graphics.StrokeCap.Round)) }
                                    else if (i == 6) drawChest(Offset(center.x, center.y + size.height * 0.1f), size.width * 0.95f, 0f)
                                    else drawGift(center, size.minDimension * 0.42f, ArcPalette[listOf(1, 3, 6, 7, 2, 8)[i]])
                                }
                                Text("$coins", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.giftReady) JuicyButton(s.claim + " · " + s.giftDay(state.giftIndex + 1), {
                        onGift(); fx.coins(giftAt, 10, density); fx.sparkle(giftAt, px = density)
                    }, Modifier.fillMaxWidth(), glow = true)
                    else {
                        state.giftPrize?.let { Text(s.plusCoins(it), style = MaterialTheme.typography.titleMedium, color = LocalArcExtras.current.success, modifier = Modifier.popIn()) }
                        Text(s.giftTomorrow, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Panel(s.dailySpin) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        SpinWheel(
                            state.spinResult, Modifier.size(250.dp).onGloballyPositioned { wheelAt = it.boundsInRoot().center }, ready = state.spinReady,
                            onTick = { onCue(com.gumygam.arcabba.feedback.Cue.TICK) },
                            onSettled = { prize ->
                                settled = true
                                onCue(if (prize >= 50) com.gumygam.arcabba.feedback.Cue.BIG_WIN else com.gumygam.arcabba.feedback.Cue.SOLVED)
                                fx.coins(wheelAt, (prize / 5).coerceIn(6, 20), density); fx.sparkle(wheelAt, 20, px = density)
                                if (prize >= 50) fx.confetti(wheelAt, 90, density)
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                        if (state.spinReady) JuicyButton(s.spin, onSpin, Modifier.widthIn(min = 180.dp), glow = true)
                        else {
                            if (settled || state.spinResult == null) state.spinResult?.let {
                                Text(s.spinWon(it.prize), style = MaterialTheme.typography.titleLarge, color = LocalArcExtras.current.success, modifier = Modifier.popIn())
                            }
                            if (settled || state.spinResult == null) Text(s.spinUsed, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Panel(s.chests) {
                    val calm = reducedMotion()
                    val open = remember { Animatable(if (state.chestPrize != null && state.chestTick == 0) 1f else 0f) }
                    var shown by remember { mutableStateOf(if (state.chestTick == 0) state.chestPrize else null) }
                    val wobble by com.gumygam.arcabba.ui.fx.loop(1100, reverse = true)
                    val turn by com.gumygam.arcabba.ui.fx.loop(9000)
                    LaunchedEffect(state.chestTick) {
                        if (state.chestTick == 0 || state.chestPrize == null) return@LaunchedEffect
                        shown = null
                        if (calm) open.snapTo(1f) else { open.snapTo(0f); open.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
                        shown = state.chestPrize
                        fx.coins(chestAt, (state.chestPrize / 5).coerceIn(6, 22), density); fx.sparkle(chestAt, 18, px = density)
                        if (state.chestPrize >= 100) fx.confetti(chestAt, 90, density)
                        if (state.chests > 0) { delay(2200); shown = null; if (!calm) open.animateTo(0f, tween(300)) else open.snapTo(0f) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(
                            Modifier.size(96.dp).onGloballyPositioned { chestAt = it.boundsInRoot().center }
                                .clickable(enabled = state.chests > 0, onClickLabel = s.openChest, role = Role.Button, onClick = onOpenChest),
                        ) {
                            val c = Offset(center.x, center.y + size.height * 0.12f)
                            if (open.value > 0.05f) drawRays(Offset(c.x, c.y - size.height * 0.1f), size.minDimension * 0.62f, com.gumygam.arcabba.ui.fx.GoldLight.copy(alpha = 0.55f * open.value), turn * 360f)
                            val ready = state.chests > 0 && open.value < 0.05f
                            rotate(if (ready) (wobble - 0.5f) * 9f else 0f, Offset(c.x, c.y + size.height * 0.25f)) {
                                drawChest(c, size.width * 0.74f, open.value, if (state.chests > 0 || open.value > 0f) Color(0xFF9C5A1E) else Color(0xFF4A4F5E))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            if (state.chests > 0) Text(s.chestsReady(state.chests), style = MaterialTheme.typography.titleMedium)
                            shown?.let { Text(s.chestWon(it), color = LocalArcExtras.current.success, style = MaterialTheme.typography.titleMedium, modifier = Modifier.popIn(key = state.chestTick)) }
                            Text(s.chestProgress(state.chestWinsLeft), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (state.chests > 0) {
                        Spacer(Modifier.height(10.dp))
                        JuicyButton(s.openChest, onOpenChest, Modifier.fillMaxWidth(), color = ArcPalette[7], onColor = Color(0xFF2A1200), glow = true)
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
            val frac by androidx.compose.animation.core.animateFloatAsState(if (xpNeed <= 0) 0f else (xpIn / xpNeed.toFloat()).coerceIn(0f, 1f), tween(700), label = "xp")
            LinearProgressIndicator(
                progress = { frac },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).shine(3200),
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

/** A wrapped present, [r] pixels from centre to edge. */
fun DrawScope.drawGift(c: Offset, r: Float, color: Color) {
    drawRoundRect(lerp(color, Color.Black, 0.3f), Offset(c.x - r, c.y - r * 0.45f), Size(2 * r, r * 1.45f), CornerRadius(r * 0.18f))
    drawRoundRect(color, Offset(c.x - r, c.y - r * 0.45f), Size(2 * r, r * 1.3f), CornerRadius(r * 0.18f))
    drawRoundRect(lerp(color, Color.White, 0.2f), Offset(c.x - r * 1.1f, c.y - r * 0.8f), Size(2.2f * r, r * 0.5f), CornerRadius(r * 0.14f))
    drawRect(Color(0xFFFFDC00), Offset(c.x - r * 0.16f, c.y - r * 0.8f), Size(r * 0.32f, r * 1.75f))
    drawCircle(Color(0xFFFFDC00), r * 0.24f, Offset(c.x - r * 0.26f, c.y - r * 0.95f)); drawCircle(Color(0xFFFFDC00), r * 0.24f, Offset(c.x + r * 0.26f, c.y - r * 0.95f))
}

/**
 * The prize wheel: a gold rim with chasing lights, a pointer that flicks as the pegs pass, and a long
 * slowing spin onto the winning segment. Snaps under reduced motion.
 */
@Composable
fun SpinWheel(
    result: SpinResult?, modifier: Modifier = Modifier, size: Dp = 220.dp, ready: Boolean = false,
    onTick: () -> Unit = {}, onSettled: (Int) -> Unit = {},
) {
    val prizes = Rewards.SPIN_PRIZES
    val seg = 360f / prizes.size
    val angle = remember { Animatable(0f) }
    val calm = reducedMotion()
    val tick by androidx.compose.runtime.rememberUpdatedState(onTick)
    val done by androidx.compose.runtime.rememberUpdatedState(onSettled)
    var spinning by remember { mutableStateOf(false) }
    LaunchedEffect(result) {
        if (result != null) {
            val target = 360f * 7 - (result.segment + 0.5f) * seg
            if (calm) angle.snapTo(target) else {
                spinning = true
                var last = 0
                angle.animateTo(target, tween(4800, easing = androidx.compose.animation.core.CubicBezierEasing(0.1f, 0.55f, 0.1f, 1f))) {
                    val now = (value / seg).toInt()
                    if (now != last) { last = now; tick() }
                }
                spinning = false
            }
            done(result.prize)
        }
    }
    val chase by com.gumygam.arcabba.ui.fx.loop(1600)
    val measurer = rememberTextMeasurer()
    val colours = listOf(1, 2, 3, 6, 8, 7, 9, 4).map { ArcPalette[it] }
    val desc = LocalStrings.current.dailySpin
    PhysicalLtr {
        Canvas(modifier.semantics { contentDescription = desc }) {
            val full = this.size.minDimension / 2
            val r = full * 0.84f
            val centre = Offset(this.size.width / 2, this.size.height / 2)
            // glow, rim and bulbs
            if (ready || spinning) drawCircle(Brush.radialGradient(listOf(com.gumygam.arcabba.ui.fx.Gold.copy(alpha = 0.35f), Color.Transparent), centre, full * 1.15f), full * 1.15f, centre)
            drawCircle(com.gumygam.arcabba.ui.fx.GoldDark, full * 0.98f, Offset(centre.x, centre.y + full * 0.03f))
            drawCircle(Brush.verticalGradient(listOf(com.gumygam.arcabba.ui.fx.GoldLight, com.gumygam.arcabba.ui.fx.Gold)), full * 0.97f, centre)
            rotate(angle.value, centre) {
                prizes.forEachIndexed { i, prize ->
                    drawArc(Brush.radialGradient(listOf(lerp(colours[i], Color.Black, 0.25f), colours[i], lerp(colours[i], Color.White, 0.18f)), centre, r),
                        startAngle = -90f + i * seg, sweepAngle = seg, useCenter = true, topLeft = Offset(centre.x - r, centre.y - r), size = Size(2 * r, 2 * r))
                    rotate(i * seg, centre) { drawLine(Color.White.copy(alpha = 0.7f), centre, Offset(centre.x, centre.y - r), full * 0.012f) }
                    rotate((i + 0.5f) * seg, centre) {
                        val dark = i == 7 || i == 4
                        val layout = measurer.measure("$prize", TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, color = if (dark) Color.Black else Color.White))
                        drawText(layout, topLeft = Offset(centre.x - layout.size.width / 2f, centre.y - r * 0.86f))
                        with(com.gumygam.arcabba.ui.fx.CoinDraw) { coin(Offset(centre.x, centre.y - r * 0.5f), r * 0.085f) }
                    }
                }
            }
            for (k in 0 until 16) {
                val a = (k * 22.5f - 90f) * Math.PI.toFloat() / 180f
                val on = (k + (chase * 16).toInt()) % 2 == 0
                val p = Offset(centre.x + kotlin.math.cos(a) * full * 0.905f, centre.y + kotlin.math.sin(a) * full * 0.905f)
                if (on) drawCircle(Color.White.copy(alpha = 0.5f), full * 0.06f, p)
                drawCircle(if (on) Color.White else Color(0xFFB8860B), full * 0.033f, p)
            }
            // hub
            drawCircle(com.gumygam.arcabba.ui.fx.GoldDark, r * 0.2f, Offset(centre.x, centre.y + r * 0.02f))
            drawCircle(Brush.radialGradient(listOf(com.gumygam.arcabba.ui.fx.GoldLight, com.gumygam.arcabba.ui.fx.Gold), centre, r * 0.2f), r * 0.19f, centre)
            with(com.gumygam.arcabba.ui.fx.CoinDraw) { star(centre, r * 0.11f, Color.White) }
            // pointer: flicks back each time a peg passes under it
            val frac = (angle.value / seg) % 1f
            val flick = if (spinning) -22f * (1f - frac).coerceIn(0f, 1f).let { it * it * it } else 0f
            rotate(flick, Offset(centre.x, centre.y - full * 0.97f)) {
                val p = Path().apply {
                    moveTo(centre.x - full * 0.1f, centre.y - full * 1.0f); lineTo(centre.x + full * 0.1f, centre.y - full * 1.0f)
                    lineTo(centre.x, centre.y - full * 0.76f); close()
                }
                drawPath(p, Color(0xFFE8343A)); drawPath(p, Color.White, style = Stroke(full * 0.025f))
                drawCircle(Color.White, full * 0.035f, Offset(centre.x, centre.y - full * 0.95f))
            }
        }
    }
}
