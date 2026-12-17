package com.gumygam.arcabba.ui.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.core.arcade.RunnerLevel
import com.gumygam.arcabba.core.arcade.RunnerWorld
import com.gumygam.arcabba.feedback.Cue
import com.gumygam.arcabba.ui.fx.FrameLoop
import com.gumygam.arcabba.ui.fx.Gold
import com.gumygam.arcabba.ui.fx.GoldLight
import com.gumygam.arcabba.ui.fx.Particle
import com.gumygam.arcabba.ui.fx.Particles
import com.gumygam.arcabba.ui.fx.drawSpark
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.theme.ArcPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Two colours per level: sky and accent. */
fun runnerTheme(level: Int): Pair<Color, Color> = listOf(
    Color(0xFF1B2A6B) to Color(0xFF7FDBFF), Color(0xFF2B1B6B) to Color(0xFFF012BE), Color(0xFF0E4D45) to Color(0xFF5EF0A0),
    Color(0xFF5A1E3C) to Color(0xFFFF851B), Color(0xFF14365F) to Color(0xFFFFDC00), Color(0xFF3D1466) to Color(0xFF7FDBFF),
    Color(0xFF5E1414) to Color(0xFFFFDC00), Color(0xFF101018) to Color(0xFFF012BE),
)[level % 8]

fun heroColor(id: String, t: Float = 0f): Color = when (id) {
    "hero_sun" -> Color(0xFFFFDC00); "hero_mint" -> Color(0xFF5EF0A0); "hero_berry" -> Color(0xFFF012BE); "hero_ember" -> Color(0xFFFF851B)
    "hero_glitch" -> ArcPalette[1 + ((t * 6f).toInt() % 9 + 9) % 9]
    else -> Color(0xFF7FDBFF)
}

/** The hero: a rolling orb with the mascot's eyes. [squash] > 0 stretches it tall, < 0 flattens it. */
fun DrawScope.drawHero(c: Offset, r: Float, color: Color, roll: Float, squash: Float = 0f) {
    val w = r * (1f - squash * 0.25f); val h = r * (1f + squash * 0.25f)
    drawOval(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), c, r * 2.2f), Offset(c.x - r * 2.2f, c.y - r * 2.2f), Size(r * 4.4f, r * 4.4f))
    drawOval(lerp(color, Color.Black, 0.35f), Offset(c.x - w, c.y - h + r * 0.1f), Size(2 * w, 2 * h))
    drawOval(color, Offset(c.x - w, c.y - h), Size(2 * w, 2 * h * 0.96f))
    rotate(roll, c) { drawArc(Color.White.copy(alpha = 0.35f), 200f, 70f, false, Offset(c.x - w * 0.75f, c.y - h * 0.75f), Size(w * 1.5f, h * 1.5f), style = Stroke(r * 0.16f, cap = StrokeCap.Round)) }
    val dark = Color(0xFF07080B)
    for (x in listOf(-0.08f, 0.42f)) drawOval(dark, Offset(c.x + r * x - r * 0.13f, c.y - h * 0.38f), Size(r * 0.26f, h * 0.44f))
}

class RunnerView(level: RunnerLevel) {
    var world = RunnerWorld(level)
    val fx = Particles(300)
    var acc = 0f
    var shake = 0f
    var deadFor = 0f
    var attempt = 1
    val trail = ArrayList<Offset>()
}

/**
 * One level of Beat Hop. Tap (or hold) anywhere to jump. [onDeath] and [onWin] fire once per attempt;
 * after a crash the level restarts by itself.
 */
@Composable
fun RunnerPlay(view: RunnerView, hero: String, onCue: (Cue) -> Unit, onDeath: (percent: Int) -> Unit, onWin: (gems: Int) -> Unit, onRestart: () -> Unit, paused: Boolean = false) {
    val s = LocalStrings.current
    var frame by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    val level = view.world.level
    val (sky, accent) = runnerTheme(level.index)

    FrameLoop(!paused && !done) { dt ->
        val w = view.world
        if (w.dead) {
            view.deadFor += dt
            if (view.deadFor > 0.75f) {
                view.world = RunnerWorld(level); view.deadFor = 0f; view.attempt++; view.trail.clear(); onRestart()
            }
        } else if (!w.won) {
            view.acc += dt
            var n = 0
            while (view.acc >= RunnerWorld.DT && n < 10) {
                view.acc -= RunnerWorld.DT; n++
                w.step(held)
                when (w.event) {
                    1, 3 -> onCue(Cue.JUMP)
                    2 -> onCue(Cue.WHOOSH)
                    4 -> { onCue(Cue.COIN); view.fx.burst(w.x + 0.4f, w.y + 1.2f, 12, 5f, 0.3f, listOf(GoldLight, Gold), kind = 3, life = 0.5f) }
                    5 -> view.fx.burst(w.x + 0.4f, w.y, 4, 2.5f, 0.14f, listOf(accent, Color.White), kind = 1, life = 0.3f)
                }
                if (w.dead) {
                    view.shake = 1f
                    view.fx.burst(w.x + 0.4f, w.y + 0.4f, 34, 9f, 0.24f, listOf(heroColor(hero, w.time), Color.White, accent), kind = 0, gravity = -18f, life = 0.8f)
                    onCue(Cue.CRASH); onDeath(w.percent)
                    break
                }
                if (w.won) { done = true; onCue(Cue.BIG_WIN); onWin(w.gems); break }
            }
            view.trail += Offset(w.x, w.y)
            if (view.trail.size > 9) view.trail.removeAt(0)
        }
        view.fx.step(dt)
        view.shake = if (view.shake < 0.02f) 0f else view.shake * (1f - (dt * 9f).coerceAtMost(0.9f))
        frame++
    }

    Box(
        Modifier.fillMaxSize().semantics { contentDescription = s.runnerName }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    view.world.press(); held = true
                    waitForUpOrCancellation()
                    held = false
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            frame
            val w = view.world
            val t = w.time
            val tile = size.width / 11.5f
            val groundY = size.height * 0.7f
            val pulse = (1f - w.beatPhase).let { it * it }
            val shx = sin(frame * 1.7f) * view.shake * tile * 0.3f; val shy = cos(frame * 2.1f) * view.shake * tile * 0.25f
            val camX = w.x - 2.5f
            fun sx(x: Float) = (x - camX) * tile + shx
            fun sy(y: Float) = groundY - y * tile + shy

            // sky that breathes with the beat
            drawRect(Brush.verticalGradient(listOf(lerp(sky, accent, 0.10f + 0.10f * pulse), lerp(sky, Color.Black, 0.55f))))
            // far stars
            for (k in 0 until 36) {
                val x = (((k * 97.3f - camX * tile * 0.08f) % size.width) + size.width) % size.width
                val y = (k * 53.7f) % (groundY * 0.9f)
                drawCircle(Color.White.copy(alpha = 0.25f + 0.35f * ((k % 5) / 5f) * (0.5f + 0.5f * pulse)), tile * 0.05f, Offset(x, y))
            }
            // an equaliser skyline, two layers deep
            for (layer in 0..1) {
                val par = if (layer == 0) 0.25f else 0.5f
                val bw = tile * (if (layer == 0) 1.5f else 1.0f)
                val first = ((camX * tile * par) / bw).toInt() - 1
                for (i in first..first + (size.width / bw).toInt() + 3) {
                    val seed = abs(sin(i * 12.9898f + layer * 4.1f) * 43758.547f) % 1f
                    val h = tile * (1.2f + seed * (if (layer == 0) 5.5f else 3.2f)) * (0.82f + 0.18f * pulse * (0.4f + seed))
                    val x = i * bw - camX * tile * par
                    drawRect(lerp(sky, accent, if (layer == 0) 0.16f else 0.3f).copy(alpha = if (layer == 0) 0.6f else 0.8f), Offset(x, groundY - h), Size(bw * 0.82f, h))
                }
            }
            // tiles
            val c0 = (camX - 1f).toInt().coerceAtLeast(-2); val c1 = (camX + 14f).toInt()
            for (c in c0..c1) {
                val x = sx(c.toFloat())
                if (level.at(c, 0) == '#' || c < 0) {
                    drawRect(Brush.verticalGradient(listOf(lerp(sky, Color.Black, 0.25f), lerp(sky, Color.Black, 0.8f)), groundY + shy, size.height), Offset(x, groundY + shy), Size(tile + 1f, size.height - groundY))
                    drawRect(accent.copy(alpha = 0.75f + 0.25f * pulse), Offset(x, groundY + shy), Size(tile + 1f, tile * 0.09f))
                    // one glowing seam per beat, and a studded strip under the edge
                    if (c % 4 == 0) drawRect(Brush.verticalGradient(listOf(accent.copy(alpha = 0.5f), Color.Transparent), groundY + shy, groundY + shy + tile * 3f), Offset(x, groundY + shy + tile * 0.09f), Size(tile * 0.07f, tile * 3f))
                    drawRoundRect(accent.copy(alpha = 0.22f + 0.2f * pulse * (if (c % 2 == 0) 1f else 0.3f)), Offset(x + tile * 0.2f, groundY + shy + tile * 0.3f), Size(tile * 0.6f, tile * 0.16f), CornerRadius(tile * 0.08f))
                }
                for (r in 1 until RunnerLevel.ROWS) {
                    val top = sy(r.toFloat())
                    when (level.at(c, r)) {
                        '#' -> {
                            drawRoundRect(lerp(accent, Color.Black, 0.55f), Offset(x, top), Size(tile, tile), CornerRadius(tile * 0.12f))
                            drawRoundRect(lerp(accent, Color.Black, 0.25f), Offset(x + tile * 0.08f, top + tile * 0.08f), Size(tile * 0.84f, tile * 0.84f), CornerRadius(tile * 0.1f))
                            drawRoundRect(accent, Offset(x, top), Size(tile, tile), CornerRadius(tile * 0.12f), style = Stroke(tile * 0.06f))
                        }
                        '^' -> { // a cluster of crystal shards
                            val base = top + tile
                            val hot = Color(0xFFFF3B6B)
                            drawPath(Path().apply { moveTo(x + tile * 0.12f, base); lineTo(x + tile * 0.4f, base - tile * 0.82f); lineTo(x + tile * 0.62f, base); close() }, hot)
                            drawPath(Path().apply { moveTo(x + tile * 0.4f, base - tile * 0.82f); lineTo(x + tile * 0.62f, base); lineTo(x + tile * 0.45f, base); close() }, lerp(hot, Color.Black, 0.3f))
                            drawPath(Path().apply { moveTo(x + tile * 0.5f, base); lineTo(x + tile * 0.72f, base - tile * 0.55f); lineTo(x + tile * 0.9f, base); close() }, lerp(hot, Color.White, 0.3f))
                            drawSpark(Offset(x + tile * 0.4f, base - tile * 0.82f), tile * 0.14f * (0.6f + 0.4f * pulse), Color.White, t * 90f)
                        }
                        'o' -> {
                            val i = level.gems.indexOf(c to r)
                            if (i >= 0 && w.gems and (1 shl i) == 0) {
                                val cc = Offset(x + tile / 2, top + tile / 2 + sin(t * 4f + c) * tile * 0.08f)
                                drawCircle(Brush.radialGradient(listOf(GoldLight.copy(alpha = 0.5f), Color.Transparent), cc, tile * 0.8f), tile * 0.8f, cc)
                                val wd = tile * 0.3f * abs(cos(t * 3f)).coerceAtLeast(0.25f)
                                drawPath(Path().apply { moveTo(cc.x, cc.y - tile * 0.36f); lineTo(cc.x + wd, cc.y); lineTo(cc.x, cc.y + tile * 0.36f); lineTo(cc.x - wd, cc.y); close() }, Gold)
                                drawPath(Path().apply { moveTo(cc.x, cc.y - tile * 0.36f); lineTo(cc.x + wd, cc.y); lineTo(cc.x, cc.y); close() }, GoldLight)
                            }
                        }
                        'J' -> {
                            drawRoundRect(Color(0xFFFFDC00), Offset(x + tile * 0.08f, top + tile * 0.72f), Size(tile * 0.84f, tile * 0.28f), CornerRadius(tile * 0.1f))
                            for (k in 0..1) {
                                val yy = top + tile * (0.52f - k * 0.22f) - pulse * tile * 0.08f
                                drawPath(Path().apply { moveTo(x + tile * 0.3f, yy); lineTo(x + tile * 0.5f, yy - tile * 0.16f); lineTo(x + tile * 0.7f, yy) }, Color(0xFFFFDC00).copy(alpha = 0.9f - k * 0.4f), style = Stroke(tile * 0.07f, cap = StrokeCap.Round))
                            }
                        }
                        'R' -> {
                            val cc = Offset(x + tile / 2, top + tile / 2)
                            drawCircle(Color(0xFF5EF0A0).copy(alpha = 0.25f), tile * (0.5f + 0.12f * pulse), cc)
                            drawCircle(Color(0xFF5EF0A0), tile * 0.36f, cc, style = Stroke(tile * 0.1f))
                            drawCircle(Color.White, tile * 0.1f, cc)
                        }
                    }
                }
            }
            // finish gate
            val fin = sx(level.length - RunnerWorld.HERO + 0.4f)
            if (fin < size.width + tile) for (k in 0 until 10) {
                val on = k % 2 == 0
                drawRect(if (on) Color.White else Color(0xFF16181F), Offset(fin, groundY + shy - (k + 1) * tile * 0.5f), Size(tile * 0.5f, tile * 0.5f))
                drawRect(if (!on) Color.White else Color(0xFF16181F), Offset(fin + tile * 0.5f, groundY + shy - (k + 1) * tile * 0.5f), Size(tile * 0.5f, tile * 0.5f))
            }
            // hero with a fading trail
            if (!w.dead) {
                val col = heroColor(hero, t)
                view.trail.forEachIndexed { i, p ->
                    val k = (i + 1f) / (view.trail.size + 1f)
                    drawCircle(col.copy(alpha = 0.22f * k), tile * 0.36f * k, Offset(sx(p.x + 0.4f), sy(p.y + 0.4f)))
                }
                val squash = if (w.onGround) -0.25f * pulse * 0.4f else (w.vy / level.jumpV).coerceIn(-1f, 1f) * 0.8f
                drawHero(Offset(sx(w.x + 0.4f), sy(w.y + 0.4f)), tile * 0.42f, col, w.x * 140f, squash)
            }
            // particles live in tile units
            for (p in view.fx.list) {
                val k = (p.life / p.maxLife).coerceIn(0f, 1f)
                val c = Offset(sx(p.x), sy(p.y))
                when (p.kind) {
                    3 -> drawSpark(c, p.size * tile * (0.4f + k), p.color.copy(alpha = k), p.rot)
                    0 -> rotate(p.rot, c) { drawRect(p.color.copy(alpha = k), Offset(c.x - p.size * tile / 2, c.y - p.size * tile / 2), Size(p.size * tile, p.size * tile)) }
                    else -> drawCircle(p.color.copy(alpha = k), p.size * tile, c)
                }
            }
            // a flash on every beat at the screen edges
            drawRect(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.16f * pulse), Color.Transparent, Color.Transparent, accent.copy(alpha = 0.16f * pulse))))
        }
        // HUD
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            frame
            val w = view.world
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x66000000)).semantics { contentDescription = s.percentDone(w.percent) }) {
                    Box(Modifier.fillMaxWidth(w.percent / 100f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Brush.horizontalGradient(listOf(accent, Color.White))))
                }
                Spacer(Modifier.width(10.dp))
                Text("${w.percent}%", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(width = 66.dp, height = 20.dp)) {
                    for (i in 0..2) {
                        val cc = Offset(size.height / 2 + i * size.height * 1.1f, size.height / 2)
                        val got = w.gems and (1 shl i) != 0
                        val col = if (got) Gold else Color(0x66FFFFFF)
                        drawPath(Path().apply { moveTo(cc.x, cc.y - size.height * 0.45f); lineTo(cc.x + size.height * 0.34f, cc.y); lineTo(cc.x, cc.y + size.height * 0.45f); lineTo(cc.x - size.height * 0.34f, cc.y); close() }, col)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(s.attempt(view.attempt), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
            }
            if (w.tick < 240 && view.attempt == 1) Text(s.runnerHelp, color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
