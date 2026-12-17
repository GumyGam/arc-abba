package com.gumygam.arcabba.ui.arcade

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.gumygam.arcabba.core.arcade.BgBoard
import com.gumygam.arcabba.core.arcade.BgGame
import com.gumygam.arcabba.core.arcade.BgMove
import com.gumygam.arcabba.ui.components.reducedMotion
import com.gumygam.arcabba.ui.console.PhysicalLtr
import com.gumygam.arcabba.ui.fx.Gold
import com.gumygam.arcabba.ui.fx.GoldLight
import com.gumygam.arcabba.ui.i18n.LocalStrings
import kotlin.math.sin
import kotlin.random.Random

class BoardTheme(val frame: Color, val felt: Color, val pointA: Color, val pointB: Color, val light: Color, val dark: Color, val bar: Color)

fun boardTheme(id: String): BoardTheme = when (id) {
    "board_ocean" -> BoardTheme(Color(0xFF0B2A4A), Color(0xFF12466E), Color(0xFF7FDBFF), Color(0xFFF2D9A0), Color(0xFFFDF6E3), Color(0xFF0B1D33), Color(0xFF08203A))
    "board_neon" -> BoardTheme(Color(0xFF0A0A12), Color(0xFF14141F), Color(0xFFF012BE), Color(0xFF00E5FF), Color(0xFFFFFFFF), Color(0xFF2B2B3D), Color(0xFF05050A))
    "board_royal" -> BoardTheme(Color(0xFF3A1458), Color(0xFF4E1F78), Color(0xFFFFD700), Color(0xFFF5EEDC), Color(0xFFFFF8E7), Color(0xFF1C0B2B), Color(0xFF2A0E42))
    else -> BoardTheme(Color(0xFF6B3F1D), Color(0xFF1F6B45), Color(0xFFE9D8A6), Color(0xFFB5542B), Color(0xFFFBF3DC), Color(0xFF2B2420), Color(0xFF55321A))
}

class DiceTheme(val face: Color, val pip: Color)

fun diceTheme(id: String): DiceTheme = when (id) {
    "dice_ruby" -> DiceTheme(Color(0xFFD7263D), Color.White)
    "dice_onyx" -> DiceTheme(Color(0xFF1B1B22), Gold)
    "dice_gold" -> DiceTheme(Gold, Color(0xFF3A2A00))
    else -> DiceTheme(Color(0xFFFDF6E3), Color(0xFF1B1B22))
}

/** A die face, [s] pixels across, centred at [c]. */
fun DrawScope.drawDie(c: Offset, s: Float, value: Int, theme: DiceTheme, alpha: Float = 1f, tilt: Float = 0f) {
    rotate(tilt, c) {
        drawRoundRect(Color.Black.copy(alpha = 0.3f * alpha), Offset(c.x - s / 2 + s * 0.05f, c.y - s / 2 + s * 0.09f), Size(s, s), CornerRadius(s * 0.2f))
        drawRoundRect(lerp(theme.face, Color.Black, 0.25f).copy(alpha = alpha), Offset(c.x - s / 2, c.y - s / 2), Size(s, s), CornerRadius(s * 0.2f))
        drawRoundRect(theme.face.copy(alpha = alpha), Offset(c.x - s / 2, c.y - s / 2), Size(s, s * 0.94f), CornerRadius(s * 0.2f))
        val o = s * 0.26f
        val spots = when (value) {
            1 -> listOf(0f to 0f); 2 -> listOf(-1f to -1f, 1f to 1f); 3 -> listOf(-1f to -1f, 0f to 0f, 1f to 1f)
            4 -> listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f); 5 -> listOf(-1f to -1f, 1f to -1f, 0f to 0f, -1f to 1f, 1f to 1f)
            else -> listOf(-1f to -1f, 1f to -1f, -1f to 0f, 1f to 0f, -1f to 1f, 1f to 1f)
        }
        for ((dx, dy) in spots) drawCircle(theme.pip.copy(alpha = alpha), s * 0.085f, Offset(c.x + dx * o, c.y + dy * o - s * 0.03f))
    }
}

/** Where things sit on the board, for drawing and for taps. All in pixels. */
class BoardGeometry(val w: Float, val h: Float) {
    val frame = w * 0.035f
    val col = (w - 2 * frame) / 14f
    val r = col * 0.46f
    val pointH = (h - 2 * frame) * 0.41f

    /** Column 0..5 left half, 6 the bar, 7..12 right half, 13 the tray. */
    fun colX(c: Int) = frame + col * (c + 0.5f)
    fun column(abs: Int) = if (abs >= 12) (abs - 12).let { if (it >= 6) it + 1 else it } else (11 - abs).let { if (it >= 6) it + 1 else it }
    fun top(abs: Int) = abs >= 12

    /** Centre of checker number [k] (0 = nearest the edge) of [n] on a point. */
    fun checker(abs: Int, k: Int, n: Int): Offset {
        val gap = if (n <= 5) 2 * r else (pointH - 2 * r) / (n - 1)
        val x = colX(column(abs))
        return if (top(abs)) Offset(x, frame + r + k * gap) else Offset(x, h - frame - r - k * gap)
    }

    fun bar(side: Int, k: Int) = Offset(colX(6), if (side == 0) h / 2 + r * 1.4f + k * r * 1.5f else h / 2 - r * 1.4f - k * r * 1.5f)
    fun tray(side: Int) = Offset(colX(13), if (side == 0) h - frame - pointH / 2 else frame + pointH / 2)

    /** What a tap at [p] means: a point 0..23, [BgMove.BAR] for the bar, [BgMove.OFF] for the tray, or null. */
    fun hit(p: Offset): Int? {
        val c = ((p.x - frame) / col).toInt()
        if (p.x < frame || c > 13) return null
        if (c == 6) return BgMove.BAR
        if (c == 13) return BgMove.OFF
        val k = if (c > 6) c - 1 else c
        return if (p.y < h / 2) 12 + k else 11 - k
    }
}

/**
 * A move being animated: the top checker of [side] at [toAbs] is drawn flying in from point [fromAbs]
 * (or the bar), which held [fromCount] checkers before the move.
 */
data class Flight(val id: Int, val side: Int, val fromAbs: Int, val fromCount: Int, val toAbs: Int)

/**
 * The board. [selected] is a relative point of the mover (or the bar); [targets] are the absolute points
 * (or [BgMove.OFF]) the selected checker may go to. Taps are reported as absolute points.
 */
@Composable
fun BackgammonBoard(
    game: BgGame, boardId: String, diceId: String, selected: Int?, targets: Set<Int>, movable: Set<Int>,
    flight: Flight?, rollTick: Int, onTap: (Int) -> Unit, modifier: Modifier = Modifier,
) {
    val s = LocalStrings.current
    val theme = boardTheme(boardId)
    val dice = diceTheme(diceId)
    val calm = reducedMotion()
    val fly = remember(flight?.id) { Animatable(if (flight == null || calm) 1f else 0f) }
    LaunchedEffect(flight?.id) { if (flight != null && !calm) fly.animateTo(1f, tween(330, easing = FastOutSlowInEasing)) }
    val tumble = remember(rollTick) { Animatable(if (rollTick == 0 || calm) 1f else 0f) }
    LaunchedEffect(rollTick) { if (rollTick != 0 && !calm) tumble.animateTo(1f, tween(650)) }
    val glow = com.gumygam.arcabba.ui.fx.loop(1200, reverse = true)
    val measurer = rememberTextMeasurer()
    val tap by androidx.compose.runtime.rememberUpdatedState(onTap)
    val desc = s.bgBoardDesc(game.board.pips(0), game.board.pips(1))

    PhysicalLtr {
        Canvas(
            modifier.fillMaxWidth().aspectRatio(0.86f).semantics { contentDescription = desc }
                .pointerInput(Unit) { detectTapGestures { p -> BoardGeometry(size.width.toFloat(), size.height.toFloat()).hit(p)?.let { tap(it) } } },
        ) {
            val g = BoardGeometry(size.width, size.height)
            val b = game.board
            val flightFrom = flight?.let { if (it.fromAbs == BgMove.BAR) g.bar(it.side, it.fromCount - 1) else g.checker(it.fromAbs, it.fromCount - 1, it.fromCount) } ?: Offset.Zero
            // frame and felt
            drawRoundRect(lerp(theme.frame, Color.Black, 0.3f), Offset(0f, g.frame * 0.3f), size, CornerRadius(g.frame * 1.4f))
            drawRoundRect(Brush.verticalGradient(listOf(lerp(theme.frame, Color.White, 0.12f), theme.frame)), Offset.Zero, Size(size.width, size.height - g.frame * 0.3f), CornerRadius(g.frame * 1.4f))
            drawRect(theme.felt, Offset(g.frame, g.frame), Size(g.col * 13, size.height - 2 * g.frame))
            drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent, Color.Black.copy(alpha = 0.22f)), g.frame, size.height - g.frame), Offset(g.frame, g.frame), Size(g.col * 13, size.height - 2 * g.frame))
            drawRect(theme.bar, Offset(g.frame + g.col * 6, g.frame), Size(g.col, size.height - 2 * g.frame))
            drawRect(lerp(theme.bar, Color.Black, 0.3f), Offset(g.frame + g.col * 13, g.frame), Size(g.col, size.height - 2 * g.frame))
            // the 24 points
            for (abs in 0..23) {
                val x = g.colX(g.column(abs))
                val top = g.top(abs)
                val base = if (top) g.frame else size.height - g.frame
                val tip = if (top) g.frame + g.pointH else size.height - g.frame - g.pointH
                val color = if ((abs + (if (top) 1 else 0)) % 2 == 0) theme.pointA else theme.pointB
                val path = Path().apply { moveTo(x - g.col * 0.46f, base); lineTo(x + g.col * 0.46f, base); lineTo(x, tip); close() }
                drawPath(path, color.copy(alpha = 0.92f))
                if (abs in targets) {
                    drawPath(path, Gold.copy(alpha = 0.35f + 0.3f * glow.value))
                    drawCircle(GoldLight, g.r * 0.28f, Offset(x, tip + (if (top) g.r * 0.5f else -g.r * 0.5f)))
                }
            }
            if (BgMove.OFF in targets) drawRoundRect(Gold.copy(alpha = 0.35f + 0.3f * glow.value), Offset(g.frame + g.col * 13, size.height / 2), Size(g.col, size.height / 2 - g.frame), CornerRadius(g.col * 0.2f))

            fun checker(c: Offset, side: Int, lift: Float = 0f, ring: Color? = null) {
                val rr = g.r * (1f + lift * 0.22f)
                val face = if (side == 0) theme.light else theme.dark
                drawCircle(Color.Black.copy(alpha = 0.28f), rr, Offset(c.x + rr * (0.08f + lift * 0.25f), c.y + rr * (0.14f + lift * 0.5f)))
                drawCircle(lerp(face, Color.Black, 0.35f), rr, c)
                drawCircle(Brush.radialGradient(listOf(lerp(face, Color.White, 0.3f), face), Offset(c.x - rr * 0.3f, c.y - rr * 0.35f), rr * 1.3f), rr * 0.9f, Offset(c.x, c.y - rr * 0.06f))
                drawCircle(lerp(face, if (side == 0) Color.Black else Color.White, 0.18f), rr * 0.55f, Offset(c.x, c.y - rr * 0.06f), style = Stroke(rr * 0.09f))
                if (ring != null) drawCircle(ring, rr * 1.08f, c, style = Stroke(rr * 0.16f))
            }
            // checkers on the points
            for (abs in 0..23) {
                val v = b.pts[abs]
                if (v == 0) continue
                val side = if (v > 0) 0 else 1
                val n = kotlin.math.abs(v)
                val rel = b.abs(side, abs)
                val isSel = selected != null && side == game.turn && rel == selected
                val canMove = side == game.turn && rel in movable
                for (k in 0 until n) {
                    val home = g.checker(abs, k, n)
                    val last = k == n - 1
                    if (last && flight != null && flight.toAbs == abs && flight.side == side && fly.value < 1f) {
                        val t = fly.value
                        val p = Offset(flightFrom.x + (home.x - flightFrom.x) * t, flightFrom.y + (home.y - flightFrom.y) * t)
                        checker(p, side, lift = sin(t * Math.PI.toFloat()))
                    } else checker(home, side, lift = if (last && isSel) 0.5f else 0f, ring = if (last && isSel) Gold else if (last && canMove && selected == null) Gold.copy(alpha = 0.35f + 0.4f * glow.value) else null)
                }
                if (n > 5) {
                    val layout = measurer.measure("$n", TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (side == 0) Color.Black else Color.White))
                    val c = g.checker(abs, n - 1, n)
                    drawText(layout, topLeft = Offset(c.x - layout.size.width / 2f, c.y - layout.size.height / 2f))
                }
            }
            // the bar and the trays
            for (side in 0..1) {
                for (k in 0 until b.bar[side]) checker(g.bar(side, k), side, ring = if (side == game.turn && selected == BgMove.BAR && k == b.bar[side] - 1) Gold else null)
                val t = g.tray(side)
                for (k in 0 until b.off[side]) {
                    val y = if (side == 0) size.height - g.frame - (k + 1) * g.pointH / 15.5f else g.frame + k * g.pointH / 15.5f
                    drawRoundRect(if (side == 0) theme.light else theme.dark, Offset(t.x - g.col * 0.4f, y), Size(g.col * 0.8f, g.pointH / 17f), CornerRadius(g.col * 0.08f))
                }
                if (flight != null && flight.toAbs == BgMove.OFF && flight.side == side && fly.value < 1f) {
                    val tt = fly.value
                    checker(Offset(flightFrom.x + (t.x - flightFrom.x) * tt, flightFrom.y + (t.y - flightFrom.y) * tt), side, lift = sin(tt * Math.PI.toFloat()))
                }
            }
            // dice, on the mover's side of the bar
            if (game.rolled) {
                val cx = if (game.turn == 0) g.colX(10) else g.colX(3) - g.col * 0.5f
                val shown = game.roll
                val spins = tumble.value < 1f
                val rnd = Random((tumble.value * 9).toInt() + rollTick * 31)
                val leftCount = game.left.groupingBy { it }.eachCount().toMutableMap()
                val faces = if (shown[0] == shown[1]) List(4) { shown[0] } else shown
                val ds = g.col * 1.05f
                val x0 = cx - (faces.size - 1) * ds * 0.6f
                faces.forEachIndexed { i, v ->
                    val live = (leftCount[v] ?: 0) > 0
                    if (live) leftCount[v] = leftCount[v]!! - 1
                    val jump = if (spins) -sin(tumble.value * Math.PI.toFloat()) * g.col * 1.2f else 0f
                    drawDie(
                        Offset(x0 + i * ds * 1.2f, size.height / 2 + jump), ds, if (spins) rnd.nextInt(1, 7) else v, dice,
                        alpha = if (live || spins) 1f else 0.35f, tilt = if (spins) (1f - tumble.value) * 360f * (if (i % 2 == 0) 1 else -1) else (if (i % 2 == 0) -6f else 7f),
                    )
                }
            }
        }
    }
}

/** A small still board for menus and previews. */
@Composable
fun BoardPreview(boardId: String, modifier: Modifier = Modifier) {
    BackgammonBoard(BgGame(BgBoard.start(), 0, listOf(5, 3), listOf(5, 3)), boardId, "dice_ivory", null, emptySet(), emptySet(), null, 0, {}, modifier)
}
