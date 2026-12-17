package com.gumygam.arcabba.ui.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumygam.arcabba.core.arcade.DiveEvent
import com.gumygam.arcabba.core.arcade.DiveResult
import com.gumygam.arcabba.core.arcade.DiveWorld
import com.gumygam.arcabba.core.arcade.FishKind
import com.gumygam.arcabba.core.arcade.Species
import com.gumygam.arcabba.feedback.Cue
import com.gumygam.arcabba.ui.fx.FrameLoop
import com.gumygam.arcabba.ui.fx.Gold
import com.gumygam.arcabba.ui.fx.GoldLight
import com.gumygam.arcabba.ui.fx.Particle
import com.gumygam.arcabba.ui.fx.Particles
import com.gumygam.arcabba.ui.fx.drawSpark
import com.gumygam.arcabba.ui.i18n.LocalStrings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val VIEW_W = 9.5f
private val Silhouette = Color(0xFF26324A)

fun suitColor(id: String): Color = when (id) {
    "suit_teal" -> Color(0xFF1ABC9C); "suit_pink" -> Color(0xFFFF6FB5); "suit_violet" -> Color(0xFF8E5BFF)
    "suit_gold" -> Color(0xFFFFD700); else -> Color(0xFFFF851B)
}

/** Water colour at a depth in metres: bright turquoise at the top, near black in the abyss. */
fun waterColor(depth: Float): Color {
    val stops = listOf(0f to Color(0xFF35C9F2), 30f to Color(0xFF1687D2), 70f to Color(0xFF0B4A94), 110f to Color(0xFF08235C), 150f to Color(0xFF030A1E))
    if (depth <= 0f) return stops[0].second
    for (i in 1 until stops.size) if (depth <= stops[i].first) {
        val (d0, c0) = stops[i - 1]; val (d1, c1) = stops[i]
        return lerp(c0, c1, (depth - d0) / (d1 - d0))
    }
    return stops.last().second
}

/** Draws one creature, [len] pixels long, facing [dir], animated by [t] seconds. */
fun DrawScope.drawFish(sp: Species, c: Offset, len: Float, dir: Int, t: Float, silhouette: Boolean = false, flash: Boolean = false) {
    val body = if (silhouette) Silhouette else if (flash) Color.White else Color(sp.body)
    val acc = if (silhouette) Silhouette else if (flash) Color.White else Color(sp.accent)
    val dark = if (silhouette) Silhouette else Color(0xFF10131C)
    if (sp.glow && !silhouette) drawCircle(Brush.radialGradient(listOf(acc.copy(alpha = 0.45f), Color.Transparent), c, len * 0.9f), len * 0.9f, c)
    withTransform({ translate(c.x, c.y); scale(dir.toFloat(), 1f, Offset.Zero) }) {
        val wag = sin(t * 9f) * len * 0.1f
        fun tail(x: Float, h: Float, w: Float, forked: Boolean = false) {
            val p = Path().apply {
                moveTo(x, 0f); lineTo(x - w, -h + wag); if (forked) lineTo(x - w * 0.55f, wag * 0.5f); lineTo(x - w, h + wag); close()
            }
            drawPath(p, acc)
        }
        fun eye(x: Float, y: Float, r: Float) {
            if (silhouette) return
            drawCircle(Color.White, r, Offset(x, y)); drawCircle(dark, r * 0.55f, Offset(x + r * 0.2f, y))
        }
        when (sp.shape) {
            4 -> { // jellyfish: a pulsing bell with trailing arms
                val pulse = 1f + sin(t * 3.4f) * 0.08f
                val w = len * 0.5f * pulse; val h = len * 0.42f / pulse
                for (k in -2..2) {
                    val p = Path().apply {
                        moveTo(k * w * 0.36f, 0f)
                        for (s in 1..6) lineTo(k * w * 0.36f + sin(t * 3f + s * 0.9f + k) * len * 0.07f, s * len * 0.13f)
                    }
                    drawPath(p, acc.copy(alpha = 0.8f), style = Stroke(len * 0.045f, cap = StrokeCap.Round))
                }
                drawArc(body.copy(alpha = 0.85f), 180f, 180f, true, Offset(-w, -h), Size(2 * w, 2 * h))
                drawArc(acc.copy(alpha = 0.7f), 200f, 80f, false, Offset(-w * 0.7f, -h * 0.7f), Size(1.4f * w, 1.4f * h), style = Stroke(len * 0.05f, cap = StrokeCap.Round))
            }
            5 -> { // shark
                val h = len * 0.17f
                tail(-len * 0.42f, len * 0.2f, len * 0.16f, forked = true)
                drawPath(Path().apply { moveTo(-len * 0.05f, -h * 0.8f); lineTo(-len * 0.14f, -h * 2.3f); lineTo(-len * 0.24f, -h * 0.7f); close() }, body)
                drawOval(body, Offset(-len * 0.45f, -h), Size(len * 0.95f, 2 * h))
                drawArc(acc, 0f, 180f, true, Offset(-len * 0.38f, -h * 0.75f), Size(len * 0.82f, 1.7f * h))
                drawOval(body, Offset(-len * 0.45f, -h), Size(len * 0.95f, h * 1.35f))
                drawPath(Path().apply { moveTo(len * 0.05f, h * 0.3f); lineTo(-len * 0.08f, h * 1.7f); lineTo(-len * 0.12f, h * 0.4f); close() }, body)
                for (g in 0..2) drawLine(dark.copy(alpha = 0.5f), Offset(len * (0.16f - g * 0.035f), -h * 0.35f), Offset(len * (0.15f - g * 0.035f), h * 0.3f), len * 0.012f)
                eye(len * 0.33f, -h * 0.25f, len * 0.028f)
                if (!silhouette) drawLine(dark, Offset(len * 0.3f, h * 0.35f), Offset(len * 0.46f, h * 0.2f), len * 0.014f, StrokeCap.Round)
            }
            else -> {
                val (bw, bh) = when (sp.shape) { 1 -> 0.7f to 0.42f; 2 -> 0.8f to 0.16f; 3 -> 0.66f to 0.36f; else -> 0.74f to 0.26f }
                val w = len * bw; val h = len * bh
                tail(-w * 0.42f, h * 0.9f, len * 0.26f, forked = sp.shape == 2)
                if (sp.id == "lionfish") for (k in -4..4) { // fan of spines
                    val a = (-90f + k * 22f) * PI.toFloat() / 180f
                    drawLine(acc, Offset(0f, 0f), Offset(cos(a) * len * 0.55f - len * 0.05f, sin(a) * len * 0.55f), len * 0.03f, StrokeCap.Round)
                }
                if (sp.shape != 3) drawPath(Path().apply { moveTo(-w * 0.2f, -h * 0.85f); lineTo(w * 0.05f, -h * 1.5f); lineTo(w * 0.22f, -h * 0.8f); close() }, acc)
                drawOval(body, Offset(-w / 2, -h), Size(w, 2 * h))
                if (!silhouette) {
                    drawArc(Color.White.copy(alpha = 0.22f), 190f, 150f, false, Offset(-w * 0.4f, -h * 0.8f), Size(w * 0.8f, h * 1.4f), style = Stroke(h * 0.16f, cap = StrokeCap.Round))
                    for (s in 0 until sp.stripes) {
                        val x = w * (0.18f - s * 0.62f / sp.stripes.coerceAtLeast(1))
                        val hh = h * kotlin.math.sqrt((1f - (2 * x / w) * (2 * x / w)).coerceAtLeast(0f)) * 0.92f
                        drawLine(acc, Offset(x, -hh), Offset(x, hh), w * 0.07f, StrokeCap.Round)
                    }
                    if (sp.id == "puffer") for (k in 0 until 10) {
                        val a = k * 36f * PI.toFloat() / 180f
                        drawLine(acc, Offset(cos(a) * w * 0.45f, sin(a) * h * 0.9f), Offset(cos(a) * w * 0.58f, sin(a) * h * 1.2f), len * 0.02f, StrokeCap.Round)
                    }
                    if (sp.id == "swordfish") drawLine(acc, Offset(w * 0.45f, 0f), Offset(w * 0.85f, -h * 0.1f), len * 0.025f, StrokeCap.Round)
                    if (sp.id == "anglerfish") {
                        drawLine(acc, Offset(w * 0.2f, -h * 0.8f), Offset(w * 0.62f, -h * 1.5f), len * 0.02f, StrokeCap.Round)
                        drawCircle(Brush.radialGradient(listOf(Color.White, acc, Color.Transparent), Offset(w * 0.62f, -h * 1.5f), len * 0.16f), len * 0.16f, Offset(w * 0.62f, -h * 1.5f))
                        for (k in 0..3) drawLine(Color.White, Offset(w * (0.22f + k * 0.07f), h * 0.35f), Offset(w * (0.25f + k * 0.07f), h * 0.6f), len * 0.02f)
                    }
                    drawPath(Path().apply { moveTo(-w * 0.05f, h * 0.1f); lineTo(-w * 0.28f, h * 0.55f + wag * 0.4f); lineTo(w * 0.08f, h * 0.35f); close() }, acc.copy(alpha = 0.85f))
                }
                eye(w * 0.3f, -h * 0.25f, len * 0.055f)
            }
        }
    }
}

/** The diver: the app's mascot in a mask, with a tank and kicking fins. Drawn facing right, [s] pixels tall. */
fun DrawScope.drawDiver(c: Offset, s: Float, dir: Int, tilt: Float, t: Float, suit: Color, alpha: Float = 1f) {
    withTransform({ translate(c.x, c.y); scale(dir.toFloat(), 1f, Offset.Zero); rotate(tilt, Offset.Zero) }) {
        val dark = Color(0xFF10131C)
        val kick = sin(t * 8f) * s * 0.12f
        // fins
        drawPath(Path().apply { moveTo(-s * 0.42f, s * 0.1f); lineTo(-s * 0.95f, -s * 0.05f + kick); lineTo(-s * 0.9f, s * 0.25f + kick); close() }, lerp(suit, Color.Black, 0.25f).copy(alpha = alpha))
        drawPath(Path().apply { moveTo(-s * 0.42f, s * 0.22f); lineTo(-s * 0.95f, s * 0.2f - kick); lineTo(-s * 0.88f, s * 0.48f - kick); close() }, lerp(suit, Color.Black, 0.4f).copy(alpha = alpha))
        // tank
        drawRoundRect(Color(0xFFB8C2CC).copy(alpha = alpha), Offset(-s * 0.3f, -s * 0.62f), Size(s * 0.5f, s * 0.22f), CornerRadius(s * 0.1f))
        drawRoundRect(Color(0xFF7D8A96).copy(alpha = alpha), Offset(-s * 0.3f, -s * 0.48f), Size(s * 0.5f, s * 0.08f), CornerRadius(s * 0.04f))
        // body
        drawRoundRect(lerp(suit, Color.Black, 0.3f).copy(alpha = alpha), Offset(-s * 0.46f, -s * 0.4f), Size(s * 0.92f, s * 0.86f), CornerRadius(s * 0.24f))
        drawRoundRect(suit.copy(alpha = alpha), Offset(-s * 0.46f, -s * 0.44f), Size(s * 0.92f, s * 0.84f), CornerRadius(s * 0.24f))
        // mask
        drawRoundRect(dark.copy(alpha = alpha), Offset(-s * 0.16f, -s * 0.3f), Size(s * 0.66f, s * 0.42f), CornerRadius(s * 0.14f))
        drawRoundRect(Color(0xFF9FE8FF).copy(alpha = alpha), Offset(-s * 0.11f, -s * 0.25f), Size(s * 0.56f, s * 0.32f), CornerRadius(s * 0.11f))
        val blink = if ((t % 3.4f) > 3.25f) 0.15f else 1f
        for (x in listOf(0.06f, 0.3f)) drawOval(dark.copy(alpha = alpha), Offset(s * (x - 0.045f), -s * 0.09f - s * 0.07f * blink), Size(s * 0.09f, s * 0.14f * blink))
        drawArc(Color.White.copy(alpha = 0.7f * alpha), 200f, 60f, false, Offset(-s * 0.07f, -s * 0.22f), Size(s * 0.3f, s * 0.2f), style = Stroke(s * 0.035f, cap = StrokeCap.Round))
        // regulator and net launcher
        drawCircle(dark.copy(alpha = alpha), s * 0.07f, Offset(s * 0.36f, s * 0.2f))
        drawRoundRect(Color(0xFFE8EEF3).copy(alpha = alpha), Offset(s * 0.2f, s * 0.26f), Size(s * 0.5f, s * 0.12f), CornerRadius(s * 0.05f))
        drawCircle(Color(0xFF7FDBFF).copy(alpha = alpha), s * 0.08f, Offset(s * 0.72f, s * 0.32f), style = Stroke(s * 0.035f))
    }
}

/** A little treasure chest, [w] pixels wide; [open] 0..1 lifts the lid. */
fun DrawScope.drawChest(c: Offset, w: Float, open: Float, wood: Color = Color(0xFF9C5A1E)) {
    val h = w * 0.72f
    val dark = lerp(wood, Color.Black, 0.35f)
    drawRoundRect(dark, Offset(c.x - w / 2, c.y - h * 0.1f), Size(w, h * 0.6f), CornerRadius(w * 0.06f))
    drawRoundRect(wood, Offset(c.x - w / 2, c.y - h * 0.1f), Size(w, h * 0.52f), CornerRadius(w * 0.06f))
    for (x in listOf(-0.3f, 0.3f)) drawRect(Gold, Offset(c.x + w * x - w * 0.05f, c.y - h * 0.1f), Size(w * 0.1f, h * 0.52f))
    if (open > 0.02f) {
        drawRect(Color(0xFF3A1F08), Offset(c.x - w * 0.46f, c.y - h * 0.16f), Size(w * 0.92f, h * 0.1f))
        drawOval(Brush.radialGradient(listOf(GoldLight, Gold.copy(alpha = 0f)), Offset(c.x, c.y - h * 0.15f), w * 0.5f), Offset(c.x - w * 0.45f, c.y - h * 0.45f * open - h * 0.1f), Size(w * 0.9f, h * 0.6f * open + 1f))
    }
    rotate(-62f * open, Offset(c.x - w / 2, c.y - h * 0.1f)) {
        drawRoundRect(dark, Offset(c.x - w / 2, c.y - h * 0.52f), Size(w, h * 0.44f), CornerRadius(w * 0.16f))
        drawRoundRect(lerp(wood, Color.White, 0.1f), Offset(c.x - w / 2, c.y - h * 0.52f), Size(w, h * 0.36f), CornerRadius(w * 0.16f))
        for (x in listOf(-0.3f, 0.3f)) drawRect(Gold, Offset(c.x + w * x - w * 0.05f, c.y - h * 0.52f), Size(w * 0.1f, h * 0.42f))
        drawRoundRect(GoldLight, Offset(c.x - w * 0.08f, c.y - h * 0.2f), Size(w * 0.16f, h * 0.2f), CornerRadius(w * 0.03f))
    }
}

internal class Popup(val x: Float, val y: Float, val text: String, val color: Color, var life: Float = 1.1f)

/** Everything on screen that is not game rules: particles, pop-up numbers, the stick. */
class DiveView(val world: DiveWorld) {
    val fx = Particles(400)
    internal val popups = ArrayList<Popup>()
    var shake = 0f
    var acc = 0f
}

/**
 * The dive itself. [onCue] plays a sound; [onDone] is called once when the dive ends.
 * The game loop stops in UI tests, where a pre-stepped [view] is shown as a still.
 */
@Composable
fun DivePlay(view: DiveView, suit: Color, known: Set<String>, onCue: (Cue) -> Unit, onDone: (DiveResult) -> Unit, paused: Boolean = false) {
    val s = LocalStrings.current
    val w = view.world
    var frame by remember { mutableIntStateOf(0) }
    var stick by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf<Offset?>(null) }
    var firing by remember { mutableStateOf(false) }
    var reported by remember { mutableStateOf(false) }
    var clock by remember { mutableFloatStateOf(0f) }
    val measurer = rememberTextMeasurer()

    FrameLoop(!paused && !reported) { dt ->
        clock += dt
        view.acc += dt
        var steps = 0
        while (view.acc >= DiveWorld.STEP && steps < 4) {
            view.acc -= DiveWorld.STEP; steps++
            w.step(DiveWorld.STEP, stick.x, stick.y, firing)
        }
        for (e in w.events) when (e) {
            is DiveEvent.Shot -> onCue(Cue.POP)
            is DiveEvent.Hit -> { view.fx.burst(e.x, e.y, 6, 3f, 0.18f, listOf(Color.White, Color(0xFF9FE8FF)), kind = 5, life = 0.5f); onCue(Cue.TICK) }
            is DiveEvent.Caught -> {
                val sp = Species.get(e.species)
                view.fx.burst(e.x, e.y, 10, 4f, 0.22f, listOf(GoldLight, Color.White), kind = 3, life = 0.6f)
                view.popups += Popup(e.x, e.y - 0.6f, (if (e.species !in known && w.bag.count { it == e.species } == 1) s.newFish + " " else "") + "+${sp.value}", Gold)
                onCue(if (e.species == "golden") Cue.BIG_WIN else Cue.CATCH)
            }
            is DiveEvent.BagFull -> { view.popups += Popup(e.x, e.y - 0.6f, s.bagFull, Color(0xFFFF6B5E)); onCue(Cue.WRONG) }
            is DiveEvent.Hurt -> {
                view.shake = 1f
                view.fx.burst(e.x, e.y, 14, 5f, 0.2f, listOf(Color(0xFFFF4136), Color.White), kind = 1, life = 0.5f)
                view.popups += Popup(e.x, e.y - 0.8f, if (e.shark) "-10" else "-6", Color(0xFFFF6B5E))
                onCue(Cue.HURT)
            }
            is DiveEvent.Air -> { view.fx.burst(e.x, e.y, 12, 2.5f, 0.2f, listOf(Color.White), kind = 5, life = 0.8f, up = 2f); view.popups += Popup(e.x, e.y - 0.6f, s.airPlus, Color(0xFF9FE8FF)); onCue(Cue.SPLASH) }
            is DiveEvent.Chest -> { view.fx.burst(e.x, e.y, 16, 4f, 0.2f, listOf(Gold), kind = 2, life = 0.9f, up = 3f); view.popups += Popup(e.x, e.y - 0.8f, "+${e.pearls}", Gold); onCue(Cue.UNLOCK) }
            DiveEvent.LowAir -> onCue(Cue.WRONG)
        }
        w.events.clear()
        view.fx.step(dt)
        view.popups.removeAll { it.life -= dt; it.life <= 0f }
        view.shake = if (view.shake < 0.02f) 0f else view.shake * (1f - (dt * 8f).coerceAtMost(0.9f))
        // The diver breathes out a bubble now and then.
        if (w.y > 1f && (clock * 2.2f).toInt() != ((clock - dt) * 2.2f).toInt())
            view.fx.add(Particle(w.x + w.facing * 0.35f, w.y - 0.1f, 0f, -1.4f, 1.6f, 1.6f, 0.09f + (frame % 3) * 0.03f, Color.White, 5))
        frame++
        w.result?.let { if (!reported) { reported = true; onDone(it) } }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = s.diveName }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        origin = down.position; stick = Offset.Zero
                        val r = 52.dp.toPx()
                        while (true) {
                            val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            val d = ch.position - down.position
                            val l = d.getDistance()
                            stick = if (l > r) d / l else d / r
                        }
                        origin = null; stick = Offset.Zero
                    }
                },
        ) {
            frame // redraw each frame
            val t = w.time
            val px = size.width / VIEW_W
            val viewH = size.height / px
            val camX = (w.x - VIEW_W / 2).coerceIn(0f, DiveWorld.WIDTH - VIEW_W)
            val camY = (w.y - viewH * 0.42f).coerceIn(-viewH * 0.22f, DiveWorld.MAX_DEPTH - viewH + 1.5f)
            val shakeX = sin(t * 60f) * view.shake * 0.25f; val shakeY = cos(t * 53f) * view.shake * 0.2f
            fun sx(x: Float) = (x - camX + shakeX) * px
            fun sy(y: Float) = (y - camY + shakeY) * px

            // water
            drawRect(Brush.verticalGradient(listOf(waterColor(camY), waterColor(camY + viewH))))
            // sky, sun and boat above the surface
            val surf = sy(0f)
            if (surf > 0f) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF8FD3FF), Color(0xFFE8F7FF)), 0f, surf), Offset.Zero, Size(size.width, surf))
                drawCircle(Color(0xFFFFF3B0), px * 0.9f, Offset(size.width * 0.8f, surf - px * 2.2f))
                val bx = sx(DiveWorld.WIDTH / 2); val bob = sin(t * 1.6f) * px * 0.08f
                drawPath(Path().apply {
                    moveTo(bx - px * 2.2f, surf - px * 0.55f + bob); lineTo(bx + px * 2.4f, surf - px * 0.55f + bob)
                    lineTo(bx + px * 1.8f, surf + px * 0.25f + bob); lineTo(bx - px * 1.7f, surf + px * 0.25f + bob); close()
                }, Color(0xFFE8503A))
                drawRect(Color.White, Offset(bx - px * 2.2f, surf - px * 0.68f + bob), Size(px * 4.6f, px * 0.16f))
                drawRoundRect(Color(0xFFFDF6E3), Offset(bx - px * 1.0f, surf - px * 1.5f + bob), Size(px * 1.7f, px * 0.85f), CornerRadius(px * 0.12f))
                drawRoundRect(Color(0xFF7FDBFF), Offset(bx - px * 0.8f, surf - px * 1.32f + bob), Size(px * 0.5f, px * 0.4f), CornerRadius(px * 0.08f))
                drawLine(Color(0xFF5B4636), Offset(bx + px * 1.3f, surf - px * 0.6f + bob), Offset(bx + px * 1.3f, surf - px * 2.3f + bob), px * 0.07f)
                drawPath(Path().apply { moveTo(bx + px * 1.3f, surf - px * 2.3f + bob); lineTo(bx + px * 2.0f, surf - px * 2.05f + bob); lineTo(bx + px * 1.3f, surf - px * 1.8f + bob); close() }, Color(0xFFFFDC00))
                val wave = Path().apply {
                    moveTo(0f, surf)
                    var x = 0f
                    while (x <= size.width + px) { lineTo(x, surf + sin(x / px * 1.8f + t * 2f) * px * 0.09f); x += px * 0.25f }
                    lineTo(size.width, surf + px * 0.5f); lineTo(0f, surf + px * 0.5f); close()
                }
                drawPath(wave, Color.White.copy(alpha = 0.55f))
            }
            // light shafts near the top
            if (camY < 45f) for (k in 0..4) {
                val x0 = size.width * (0.1f + k * 0.2f) + sin(t * 0.4f + k) * px * 0.6f
                val a = (0.12f * (1f - camY / 45f)).coerceIn(0f, 0.12f)
                drawPath(Path().apply {
                    moveTo(x0, maxOf(surf, 0f)); lineTo(x0 + px * 1.1f, maxOf(surf, 0f)); lineTo(x0 - px * 1.5f, size.height); lineTo(x0 - px * 3.4f, size.height); close()
                }, Brush.verticalGradient(listOf(Color.White.copy(alpha = a), Color.Transparent)))
            }
            // drifting specks, in two parallax layers
            for (k in 0 until 40) {
                val layer = if (k % 2 == 0) 0.5f else 0.8f
                val wx = ((k * 7.31f + t * 0.15f) % (VIEW_W + 2f))
                val wy = (((k * 3.77f - camY * layer) % (viewH + 2f)) + viewH + 2f) % (viewH + 2f)
                drawCircle(Color.White.copy(alpha = 0.10f + 0.1f * layer), px * 0.035f * (1f + layer), Offset((wx - 1f) * px, (wy - 1f) * px))
            }
            // far reef: soft boulders, kelp and little shoals that drift slower than the diver (parallax)
            val far = lerp(waterColor(w.y), Color.Black, 0.28f)
            val pcx = camX * 0.5f; val pcy = camY * 0.6f
            var by = ((pcy / 7f).toInt() - 1) * 7f
            while (by < pcy + viewH + 7f) {
                val seed = abs(sin(by * 12.9898f) * 43758.547f) % 1f
                val bx = (seed * 1.7f % 1f) * (VIEW_W + 6f) - 3f - pcx % 3f
                val cx = bx * px; val cy = (by - pcy) * px
                if (by > 6f) {
                    drawOval(far.copy(alpha = 0.55f), Offset(cx - px * (1.6f + seed), cy), Size(px * (3.2f + 2f * seed), px * (1.6f + seed)))
                    for (k in 0..3) {
                        val sway = sin(t * 0.9f + k + by) * px * 0.25f
                        drawPath(Path().apply {
                            moveTo(cx + (k - 1.5f) * px * 0.5f, cy + px * 0.3f)
                            quadraticTo(cx + (k - 1.5f) * px * 0.5f + sway, cy - px * (0.9f + 0.3f * k), cx + (k - 1.5f) * px * 0.5f + sway * 1.6f, cy - px * (1.8f + 0.5f * k))
                        }, far.copy(alpha = 0.5f), style = Stroke(px * 0.16f, cap = StrokeCap.Round))
                    }
                    val shoalX = ((seed * 9f + t * 0.05f * (if (seed > 0.5f) 1 else -1)) % 1f + 1f) % 1f * (size.width + px * 4f) - px * 2f
                    for (k in 0..5) drawOval(far.copy(alpha = 0.6f), Offset(shoalX + (k % 3) * px * 0.45f, cy - px * 2.8f + (k / 3) * px * 0.3f + sin(t * 2f + k) * px * 0.05f), Size(px * 0.3f, px * 0.11f))
                }
                by += 7f
            }
            // reef walls with coral and swaying weed
            val rock = lerp(Color(0xFF3B4C6B), Color(0xFF0B1020), (w.y / 150f).coerceIn(0f, 1f))
            for (side in 0..1) {
                val wallX = if (side == 0) 0f else DiveWorld.WIDTH
                val path = Path()
                val y0 = maxOf(camY, 0f)
                var y = y0
                path.moveTo(sx(wallX + (if (side == 0) -3f else 3f)), sy(y0))
                while (y <= camY + viewH + 0.5f) {
                    val bump = 0.55f + sin(y * 0.9f + side * 2f) * 0.3f + sin(y * 2.7f) * 0.14f
                    path.lineTo(sx(wallX + (if (side == 0) bump else -bump)), sy(y)); y += 0.4f
                }
                path.lineTo(sx(wallX + (if (side == 0) -3f else 3f)), sy(y)); path.close()
                drawPath(path, rock)
                var wy = (camY / 3f).toInt() * 3f
                while (wy < camY + viewH + 2f) {
                    if (wy > 1.5f) {
                        val base = Offset(sx(wallX + (if (side == 0) 0.5f else -0.5f)), sy(wy))
                        val coral = listOf(Color(0xFFFF6B8A), Color(0xFFFFA24D), Color(0xFF8E5BFF), Color(0xFF2ECC71))[((wy / 3f).toInt() + side) % 4]
                        val sway = sin(t * 1.5f + wy) * px * 0.15f
                        for (b in -1..1) {
                            val tip = Offset(base.x + (if (side == 0) 1 else -1) * px * (0.55f + 0.12f * b) + sway, base.y - px * (0.5f + 0.3f * b))
                            drawLine(lerp(coral, rock, 0.25f), base, tip, px * 0.14f, StrokeCap.Round)
                            drawCircle(coral, px * 0.13f, tip)
                        }
                        drawCircle(lerp(coral, Color.White, 0.25f), px * 0.2f, Offset(base.x, base.y + px * 0.9f))
                        drawCircle(lerp(coral, rock, 0.3f), px * 0.3f, Offset(base.x - (if (side == 0) 1 else -1) * px * 0.1f, base.y + px * 1.3f))
                    }
                    wy += 3f
                }
            }
            // sea floor
            val floor = sy(DiveWorld.MAX_DEPTH - 0.2f)
            if (floor < size.height) drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2440), Color(0xFF0A0814)), floor, size.height), Offset(0f, floor), Size(size.width, size.height - floor))

            // air vents and chests
            for (p in w.pickups) {
                if (abs(p.y - w.y) > viewH) continue
                val c = Offset(sx(p.x), sy(p.y))
                if (p.chest) {
                    drawOval(rock, Offset(c.x - px * 1.1f, c.y + px * 0.25f), Size(px * 2.2f, px * 0.6f))
                    if (!p.taken) drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.35f + 0.15f * sin(t * 3f)), Color.Transparent), c, px * 1.3f), px * 1.3f, c)
                    drawChest(c, px * 0.95f, if (p.taken) 1f else 0f)
                } else {
                    val ready = p.cooldown <= 0f
                    for (b in 0..5) {
                        val ph = (t * 0.7f + b / 6f) % 1f
                        drawCircle(Color.White.copy(alpha = (if (ready) 0.7f else 0.2f) * (1f - ph)), px * (0.08f + 0.1f * ph), Offset(c.x + sin(ph * 9f + b) * px * 0.25f, c.y - ph * px * 1.8f), style = Stroke(px * 0.03f))
                    }
                    drawCircle(Color(0xFF9FE8FF).copy(alpha = if (ready) 0.9f else 0.25f), px * 0.3f, c, style = Stroke(px * 0.06f))
                    if (ready) drawCircle(Color.White.copy(alpha = 0.35f), px * 0.3f, c)
                }
            }
            // creatures
            for (f in w.fish) {
                if (f.state == 2 || abs(f.y - w.y) > viewH) continue
                val c = Offset(sx(f.x), sy(f.y))
                drawFish(f.sp, c, f.sp.size * px * 1.25f, f.dir, f.t + f.seed, flash = f.hitFlash > 0f)
                if (f.state == 1) {
                    val r = f.sp.size * px * 0.85f
                    drawCircle(Color.White.copy(alpha = 0.18f), r, c); drawCircle(Color.White.copy(alpha = 0.8f), r, c, style = Stroke(px * 0.05f))
                    drawCircle(Color.White, r * 0.14f, Offset(c.x - r * 0.4f, c.y - r * 0.45f))
                } else if (f.sp.kind == FishKind.SHARK && f.scared > 0f) for (k in 0..2) drawSpark(Offset(c.x + cos(t * 5f + k * 2.1f) * px * 0.8f, c.y - px * 0.9f + sin(t * 5f + k * 2.1f) * px * 0.2f), px * 0.16f, GoldLight, t * 200f)
            }
            // bubble shots
            for (b in w.bubbles) {
                val c = Offset(sx(b.x), sy(b.y))
                drawCircle(Color.White.copy(alpha = 0.25f), px * 0.24f, c); drawCircle(Color.White, px * 0.24f, c, style = Stroke(px * 0.05f))
                drawCircle(Color.White, px * 0.05f, Offset(c.x - px * 0.09f, c.y - px * 0.09f))
            }
            // the diver
            val blinkOut = w.invuln > 0f && (t * 12f).toInt() % 2 == 0
            val tilt = (w.vy / (w.speed + 0.01f) * 28f).coerceIn(-35f, 35f)
            drawDiver(Offset(sx(w.x), sy(w.y)), px * 1.15f, w.facing, tilt, t, suit, if (blinkOut) 0.35f else 1f)
            // effects (in world metres)
            withTransform({ translate((-camX + shakeX) * px, (-camY + shakeY) * px); scale(px, px, Offset.Zero) }) { view.fx.draw(this) }
            for (p in view.popups) {
                val k = (p.life / 1.1f).coerceIn(0f, 1f)
                val layout = measurer.measure(p.text, TextStyle(color = p.color.copy(alpha = minOf(1f, k * 2f)), fontSize = 17.sp, fontWeight = FontWeight.Bold))
                drawText(layout, topLeft = Offset(sx(p.x) - layout.size.width / 2f, sy(p.y) - (1f - k) * px * 1.2f))
            }
            // darkness of the deep, with the diver's lamp
            val dark = ((w.y - 55f) / 80f).coerceIn(0f, 0.78f)
            if (dark > 0f) drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFF01030A).copy(alpha = dark)), Offset(sx(w.x), sy(w.y)), px * 5.2f))
            if (w.deep) drawRect(Color(0xFFFF4136).copy(alpha = 0.07f + 0.05f * sin(t * 6f)))
            if (w.air < 12f && w.y > 0.8f) drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0xFFFF4136).copy(alpha = 0.28f + 0.14f * sin(t * 8f))), center, size.maxDimension * 0.62f))
            // the stick
            origin?.let { o ->
                drawCircle(Color.White.copy(alpha = 0.12f), 52.dp.toPx(), o); drawCircle(Color.White.copy(alpha = 0.3f), 52.dp.toPx(), o, style = Stroke(2.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.55f), 22.dp.toPx(), o + stick * 52.dp.toPx())
            }
        }

        // HUD
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
            frame
            Row(verticalAlignment = Alignment.CenterVertically) {
                val frac = (w.air / w.airMax).coerceIn(0f, 1f)
                val low = w.air < 12f
                Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(11.dp)).background(Color(0x66000000)).semantics { contentDescription = s.airLeft(w.air.toInt()) }) {
                    Box(
                        Modifier.fillMaxWidth(frac).height(22.dp).clip(RoundedCornerShape(11.dp))
                            .background(Brush.horizontalGradient(if (low) listOf(Color(0xFFFF4136), Color(0xFFFF8A65)) else listOf(Color(0xFF35C9F2), Color(0xFFB8F1FF)))),
                    )
                    Text(s.air + " " + w.air.toInt().coerceAtLeast(0), Modifier.align(Alignment.Center), color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Hud(s.metres(w.y.toInt()), if (w.deep) Color(0xFFFF6B5E) else Color.White)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until w.bagSize) {
                    val id = w.bag.getOrNull(i)
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x55000000)), contentAlignment = Alignment.Center) {
                        if (id != null) Canvas(Modifier.size(22.dp)) { drawFish(Species.get(id), center, size.width * 0.95f, 1, 0f) }
                    }
                }
                Spacer(Modifier.weight(1f))
                Hud("◆ " + (w.bag.sumOf { Species.get(it).value } + w.treasure), Gold)
            }
            if (w.deep) Text(s.tooDeep, color = Color(0xFFFF8A80), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
            else if (w.air < 12f && w.y > 0.8f) Text(s.lowAir, color = Color(0xFFFF8A80), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
            else if (w.time < 6f && w.maxDepth < 3f) Text(s.diveHelp, color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
        }
        // net button
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(22.dp).size(92.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFB8F1FF), Color(0xFF1687D2))))
                .semantics { contentDescription = s.netButton }
                .pointerInput(Unit) { detectTapGestures(onPress = { firing = true; tryAwaitRelease(); firing = false }) },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(58.dp)) {
                frame
                val k = (1f - (w.cooldown / w.cooldownTime).coerceIn(0f, 1f))
                drawCircle(Color.White.copy(alpha = 0.3f), size.minDimension * 0.42f)
                drawCircle(Color.White, size.minDimension * 0.42f, style = Stroke(size.minDimension * 0.07f))
                drawArc(Color(0xFFFFDC00), -90f, 360f * k, false, Offset(size.width * 0.03f, size.height * 0.03f), Size(size.width * 0.94f, size.height * 0.94f), style = Stroke(size.minDimension * 0.06f, cap = StrokeCap.Round))
                drawCircle(Color.White, size.minDimension * 0.08f, Offset(size.width * 0.38f, size.height * 0.36f))
            }
        }
    }
}

@Composable
private fun Hud(text: String, color: Color) {
    Text(
        text, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x66000000)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
