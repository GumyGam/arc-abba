package com.gumygam.arcabba.ui.fx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.ui.components.reducedMotion
import com.gumygam.arcabba.ui.theme.ArcPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val Gold = Color(0xFFFFC928)
val GoldDark = Color(0xFFB8860B)
val GoldLight = Color(0xFFFFF3B0)

/** Calls [onFrame] with the seconds since the last frame, every frame, while [running]. Stops in UI tests. */
@Composable
fun FrameLoop(running: Boolean = true, onFrame: (dt: Float) -> Unit) {
    val cb by rememberUpdatedState(onFrame)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                cb(dt)
            }
        }
    }
}

/** A value that runs 0..1 over [periodMs] forever (frozen at 0 under reduced motion). */
@Composable
fun loop(periodMs: Int, reverse: Boolean = false): State<Float> {
    if (reducedMotion()) return remember { mutableStateOf(0f) }
    return rememberInfiniteTransition(label = "loop").animateFloat(
        0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), if (reverse) RepeatMode.Reverse else RepeatMode.Restart), label = "loop",
    )
}

// ---------------------------------------------------------------- particles

/** Kinds: 0 square confetti, 1 soft dot, 2 coin, 3 spark (star), 4 ring, 5 bubble. */
class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val maxLife: Float,
    val size: Float, val color: Color, val kind: Int, var rot: Float = 0f, val spin: Float = 0f, val gravity: Float = 0f, val drag: Float = 0f,
)

/** A coin on its way from where it was won to the coin counter. */
class Flyer(val from: Offset, val ctrl: Offset, val to: Offset, var t: Float, val dur: Float, val size: Float)

class Particles(private val max: Int = 600) {
    val list = ArrayList<Particle>()
    private val rnd = Random(5)
    val active get() = list.isNotEmpty()

    fun add(p: Particle) { if (list.size < max) list += p }

    /** A round burst. [speed] in px/s. */
    fun burst(x: Float, y: Float, n: Int, speed: Float, size: Float, colors: List<Color>, kind: Int = 0, gravity: Float = 0f, life: Float = 0.9f, up: Float = 0f) {
        repeat(n) {
            val a = rnd.nextFloat() * 2 * PI.toFloat()
            val s = speed * (0.35f + rnd.nextFloat() * 0.65f)
            val l = life * (0.6f + rnd.nextFloat() * 0.4f)
            add(Particle(x, y, cos(a) * s, sin(a) * s - up, l, l, size * (0.6f + rnd.nextFloat() * 0.6f), colors[rnd.nextInt(colors.size)], kind,
                rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 720f, gravity, 1.6f))
        }
    }

    fun step(dt: Float) {
        val it = list.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            p.vy += p.gravity * dt
            val d = 1f - (p.drag * dt).coerceAtMost(0.9f)
            p.vx *= d; p.vy *= d
            p.x += p.vx * dt; p.y += p.vy * dt
            p.rot += p.spin * dt
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        for (p in list) {
            val k = (p.life / p.maxLife).coerceIn(0f, 1f)
            val alpha = minOf(1f, k * 2.2f)
            when (p.kind) {
                0 -> rotate(p.rot, Offset(p.x, p.y)) {
                    drawRect(p.color.copy(alpha = alpha), Offset(p.x - p.size / 2, p.y - p.size / 2), Size(p.size, p.size * (0.5f + 0.5f * kotlin.math.abs(sin(p.rot * 0.05f)))))
                }
                1 -> drawCircle(p.color.copy(alpha = alpha * 0.9f), p.size * (0.4f + 0.6f * k), Offset(p.x, p.y))
                2 -> drawCoin(Offset(p.x, p.y), p.size, kotlin.math.abs(cos(p.rot * 0.03f)).coerceAtLeast(0.25f), alpha)
                3 -> drawSpark(Offset(p.x, p.y), p.size * (0.3f + 0.7f * k), p.color.copy(alpha = alpha), p.rot)
                4 -> drawCircle(p.color.copy(alpha = alpha * 0.8f), p.size * (1f + (1f - k) * 3f), Offset(p.x, p.y), style = Stroke(p.size * 0.35f * k + 1f))
                else -> {
                    drawCircle(p.color.copy(alpha = alpha * 0.35f), p.size, Offset(p.x, p.y))
                    drawCircle(Color.White.copy(alpha = alpha * 0.8f), p.size, Offset(p.x, p.y), style = Stroke(p.size * 0.18f))
                    drawCircle(Color.White.copy(alpha = alpha), p.size * 0.2f, Offset(p.x - p.size * 0.35f, p.y - p.size * 0.35f))
                }
            }
        }
    }
}

/** A gold coin; [flip] 0.25..1 squeezes it sideways so it looks like it is spinning. */
fun DrawScope.drawCoin(c: Offset, r: Float, flip: Float = 1f, alpha: Float = 1f) {
    val w = r * flip
    drawOval(GoldDark.copy(alpha = alpha), Offset(c.x - w, c.y - r + r * 0.12f), Size(2 * w, 2 * r))
    drawOval(Gold.copy(alpha = alpha), Offset(c.x - w, c.y - r), Size(2 * w, 2 * r))
    drawOval(GoldLight.copy(alpha = alpha * 0.9f), Offset(c.x - w * 0.62f, c.y - r * 0.62f), Size(1.24f * w, 1.24f * r), style = Stroke(r * 0.12f))
    drawOval(Color.White.copy(alpha = alpha * 0.7f), Offset(c.x - w * 0.5f, c.y - r * 0.62f), Size(w * 0.35f, r * 0.3f))
}

/** A four-point sparkle. */
fun DrawScope.drawSpark(c: Offset, r: Float, color: Color, rot: Float = 0f) {
    val p = Path()
    for (i in 0 until 8) {
        val a = (rot + i * 45f) * PI.toFloat() / 180f
        val rr = if (i % 2 == 0) r else r * 0.28f
        val x = c.x + cos(a) * rr; val y = c.y + sin(a) * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

/** A five-point star, for trophies and ratings. */
fun DrawScope.drawStar(c: Offset, r: Float, color: Color, rot: Float = -90f) {
    val p = Path()
    for (i in 0 until 10) {
        val a = (rot + i * 36f) * PI.toFloat() / 180f
        val rr = if (i % 2 == 0) r else r * 0.45f
        val x = c.x + cos(a) * rr; val y = c.y + sin(a) * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

/** Rotating rays behind a prize. */
fun DrawScope.drawRays(c: Offset, r: Float, color: Color, turn: Float, count: Int = 12) {
    val step = 360f / count
    for (i in 0 until count) {
        val a0 = (turn + i * step) * PI.toFloat() / 180f
        val a1 = (turn + i * step + step * 0.45f) * PI.toFloat() / 180f
        val p = Path().apply {
            moveTo(c.x, c.y); lineTo(c.x + cos(a0) * r, c.y + sin(a0) * r); lineTo(c.x + cos(a1) * r, c.y + sin(a1) * r); close()
        }
        drawPath(p, Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), c, r))
    }
}

// ---------------------------------------------------------------- app-wide effects layer

/** One shared layer above every screen: bursts, flying coins and screen shake. */
class FxHost {
    val particles = Particles()
    val flyers = ArrayList<Flyer>()
    var shake by mutableStateOf(0f)
    var frame by mutableIntStateOf(0)
    var calm = false
    /** Where the coin counter of the current screen is, in window coordinates. */
    var coinTarget: Offset? = null
    var onCoinArrive: (() -> Unit)? = null
    private val rnd = Random(9)
    val active get() = particles.active || flyers.isNotEmpty() || shake > 0.01f

    fun confetti(at: Offset, n: Int = 70, px: Float = 3f) {
        if (calm) return
        particles.burst(at.x, at.y, n, 520f * px / 3f, 9f * px / 3f, ArcPalette.drop(1), kind = 0, gravity = 900f * px / 3f, life = 1.5f, up = 260f * px / 3f)
        frame++
    }

    fun sparkle(at: Offset, n: Int = 14, color: Color = GoldLight, px: Float = 3f) {
        if (calm) return
        particles.burst(at.x, at.y, n, 200f * px / 3f, 10f * px / 3f, listOf(color, Color.White), kind = 3, life = 0.7f)
        particles.add(Particle(at.x, at.y, 0f, 0f, 0.45f, 0.45f, 8f * px / 3f, color, 4))
        frame++
    }

    /** Coins pop out at [from] and fly to the coin counter. */
    fun coins(from: Offset, n: Int = 8, px: Float = 3f, to: Offset? = coinTarget) {
        if (calm || to == null) return
        repeat(n.coerceAtMost(24)) { i ->
            val spread = Offset((rnd.nextFloat() - 0.5f) * 260f * px / 3f, (rnd.nextFloat() - 0.7f) * 260f * px / 3f)
            flyers += Flyer(from, from + spread, to, -i * 0.045f, 0.6f + rnd.nextFloat() * 0.25f, 11f * px / 3f)
        }
        frame++
    }

    fun shake(strength: Float = 1f) { if (!calm) { shake = maxOf(shake, strength); frame++ } }

    fun step(dt: Float) {
        particles.step(dt)
        shake = if (shake < 0.02f) 0f else shake * (1f - (dt * 9f).coerceAtMost(0.9f))
        val it = flyers.iterator()
        while (it.hasNext()) {
            val f = it.next()
            f.t += dt / f.dur
            if (f.t >= 1f) { it.remove(); onCoinArrive?.invoke(); particles.burst(f.to.x, f.to.y, 3, 120f, 7f, listOf(GoldLight), kind = 3, life = 0.35f) }
        }
        frame++
    }
}

val LocalFx = staticCompositionLocalOf { FxHost() }

/** Draws the shared effects. Put once above the whole app. The loop only runs while something is moving. */
@Composable
fun FxLayer(host: FxHost, modifier: Modifier = Modifier) {
    host.calm = reducedMotion()
    val running = host.frame >= 0 && host.active
    FrameLoop(running) { host.step(it) }
    Canvas(modifier.fillMaxSize()) {
        host.frame // redraw every step
        host.particles.draw(this)
        for (f in host.flyers) {
            if (f.t < 0f) continue
            val t = f.t; val u = 1f - t
            val e = t * t * (3f - 2f * t)
            val p = Offset(
                u * u * f.from.x + 2 * u * e * f.ctrl.x + e * e * f.to.x,
                u * u * f.from.y + 2 * u * e * f.ctrl.y + e * e * f.to.y,
            )
            drawCoin(p, f.size * (1f - 0.35f * e), kotlin.math.abs(cos(t * 14f)).coerceAtLeast(0.3f))
        }
    }
}

/** The coin and star drawings, for callers that already import other draw helpers. */
object CoinDraw {
    fun DrawScope.coin(c: Offset, r: Float) = drawCoin(c, r)
    fun DrawScope.star(c: Offset, r: Float, color: Color) = drawStar(c, r, color)
}

object FxModifiers {
    fun Modifier.shakenBy(host: FxHost): Modifier = shaken(host)
}

/** Offsets content while the shared layer is shaking. */
fun Modifier.shaken(host: FxHost): Modifier = graphicsLayer {
    val s = host.shake
    if (s > 0.01f) { translationX = sin(host.frame * 1.9f) * s * 10f * density; translationY = cos(host.frame * 2.3f) * s * 8f * density }
}

// ---------------------------------------------------------------- juicy widgets

/** Scale-and-fade in with a bounce, after [delayMs]. Instant under reduced motion. */
fun Modifier.popIn(delayMs: Int = 0, key: Any? = Unit): Modifier = composed {
    if (reducedMotion()) return@composed this
    val k = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        delay(delayMs.toLong())
        k.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }
    graphicsLayer { val v = k.value; scaleX = 0.7f + 0.3f * v; scaleY = 0.7f + 0.3f * v; alpha = v.coerceIn(0f, 1f) }
}

/** A light band that sweeps across every few seconds. */
fun Modifier.shine(periodMs: Int = 2600, color: Color = Color.White): Modifier = composed {
    val t by loop(periodMs)
    if (reducedMotion()) return@composed this
    drawWithContent {
        drawContent()
        val x = (t * 2.2f - 0.6f) * size.width
        val w = size.width * 0.28f
        drawRect(
            Brush.linearGradient(listOf(Color.Transparent, color.copy(alpha = 0.35f), Color.Transparent), Offset(x, 0f), Offset(x + w, size.height)),
        )
    }
}

/** Gentle breathing scale, to draw the eye to something ready to claim. */
fun Modifier.pulse(on: Boolean = true, amount: Float = 0.05f): Modifier = composed {
    val t by loop(900, reverse = true)
    if (!on) this else graphicsLayer { val s = 1f + amount * t; scaleX = s; scaleY = s }
}

/** A number that counts to its new value instead of jumping. */
@Composable
fun countUp(value: Int, ms: Int = 700): Int {
    val v by animateIntAsState(value, tween(if (reducedMotion()) 0 else ms), label = "count")
    return v
}

/**
 * A chunky game button: a coloured face on a darker base, which sinks when pressed and springs back.
 */
@Composable
fun JuicyButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary,
    onColor: Color = MaterialTheme.colorScheme.onPrimary, enabled: Boolean = true, icon: ImageVector? = null, height: Dp = 52.dp, glow: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 5.dp
    val sink by animateFloatAsState(if (pressed && enabled) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh), label = "sink")
    val face = if (enabled) color else MaterialTheme.colorScheme.surfaceVariant
    val base = lerp(face, Color.Black, 0.38f)
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.defaultMinSize(minWidth = 96.dp, minHeight = height + depth)
            .then(if (glow && enabled) Modifier.pulse(amount = 0.03f) else Modifier)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.matchParentSize().padding(top = depth).clip(shape).background(base))
        Row(
            Modifier.matchParentSize().padding(bottom = depth).offset(y = depth * sink).clip(shape)
                .background(Brush.verticalGradient(listOf(lerp(face, Color.White, 0.22f), face)))
                .then(if (glow && enabled) Modifier.shine() else Modifier)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            val fg = if (enabled) onColor else MaterialTheme.colorScheme.onSurfaceVariant
            if (icon != null) { Icon(icon, null, Modifier.size(22.dp), tint = fg); Spacer(Modifier.width(8.dp)) }
            Text(text, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/** A slow, living background: a deep gradient with drifting ARC pixels. Decorative only. */
@Composable
fun Backdrop(modifier: Modifier = Modifier, top: Color = Color(0xFF1B1F3B), bottom: Color = Color(0xFF0B0D17), dots: Int = 26) {
    val t by loop(40_000)
    val seeds = remember(dots) { val r = Random(3); List(dots) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.3f + r.nextFloat() * 0.7f, r.nextInt(1, 10).toFloat(), r.nextFloat()) } }
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(top, bottom)))
        for (s in seeds) {
            val depth = s[2]
            val y = ((s[1] - t * depth * 3f) % 1f + 1f) % 1f
            val x = s[0] + sin((t * 6f + s[4]) * 2 * PI.toFloat()) * 0.02f
            val sz = (6f + 14f * depth) * density
            drawRoundRect(
                ArcPalette[s[3].toInt()].copy(alpha = 0.08f + 0.14f * depth), Offset(x * size.width, y * size.height), Size(sz, sz), CornerRadius(sz * 0.25f),
            )
        }
    }
}

/**
 * The opening: the logo's cells drop in, Abba hops, then the app appears. About a second; skipped under
 * reduced motion. [content] is only composed once the splash is over and the data is [ready].
 */
@Composable
fun Splash(ready: Boolean, content: @Composable () -> Unit) {
    val calm = reducedMotion()
    // Saved across rotation, so the opening plays once per launch.
    var done by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(calm) }
    val k = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!calm && !done) { k.animateTo(1f, tween(1100, easing = LinearEasing)); done = true }
    }
    if (done && ready) { content(); return }
    Box(Modifier.fillMaxSize().background(Color(0xFF0E0F13)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(200.dp)) {
            val t = k.value
            val cell = size.width / 5f
            val cells = listOf(1, 8, 1, 6, 4, 7, 2, 8, 3)
            for (i in 0 until 9) {
                val local = ((t - i * 0.055f) / 0.38f).coerceIn(0f, 1f)
                val e = 1f - (1f - local) * (1f - local)
                val bounce = if (local >= 1f) 0f else (1f - e) * -size.height * 0.9f
                val x = cell + (i % 3) * cell; val y = cell * 0.6f + (i / 3) * cell + bounce
                drawRoundRect(ArcPalette[cells[i]].copy(alpha = e), Offset(x + cell * 0.06f, y + cell * 0.06f), Size(cell * 0.88f, cell * 0.88f), CornerRadius(cell * 0.2f))
            }
            // Abba's eyes open on the middle cell at the end.
            val eye = ((t - 0.7f) / 0.2f).coerceIn(0f, 1f)
            val hop = if (t > 0.75f) -kotlin.math.abs(sin((t - 0.75f) * 12.5f)) * cell * 0.25f else 0f
            for (dx in listOf(0.32f, 0.68f)) drawOval(Color(0xFF07080B), Offset(cell * 2 + cell * dx - cell * 0.07f, cell * 1.6f + cell * 0.38f + hop - cell * 0.1f * eye), Size(cell * 0.14f, cell * 0.2f * eye))
        }
    }
}
