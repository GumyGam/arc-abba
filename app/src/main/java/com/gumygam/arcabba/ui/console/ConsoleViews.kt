package com.gumygam.arcabba.ui.console

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.automirrored.filled.ArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumygam.arcabba.core.console.Dir
import com.gumygam.arcabba.core.console.Pattern
import com.gumygam.arcabba.core.console.Screen
import com.gumygam.arcabba.core.console.Shape
import com.gumygam.arcabba.core.console.Sprite
import com.gumygam.arcabba.ui.i18n.LocalStrings
import com.gumygam.arcabba.ui.theme.ArcPalette
import kotlin.math.abs

private val Floor = Color(0xFF07080B)
private val GridLine = Color(0xFF1A1D25)
private val WallTop = Color(0xFF4A505E)
private val WallSide = Color(0xFF2C3039)
private val Eye = Color(0xFF07080B)

/** Physical directions never flip: the game area is always laid out left-to-right, in every language. */
@Composable
fun PhysicalLtr(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)

/**
 * The console screen. Swipe to move, tap a cell to act on it. Directions are physical (never mirrored in RTL).
 */
@Composable
fun ConsoleCanvas(screen: Screen, onSwipe: (Dir) -> Unit, onTap: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    val swipe by rememberUpdatedState(onSwipe)
    val tap by rememberUpdatedState(onTap)
    val current by rememberUpdatedState(screen)
    val desc = LocalStrings.current.consoleScreen
    Canvas(
        modifier
            .aspectRatio(screen.cols.toFloat() / screen.rows)
            .semantics { contentDescription = desc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var last = down.position
                    while (true) {
                        val e = awaitPointerEvent()
                        val ch = e.changes.firstOrNull() ?: break
                        if (!ch.pressed) { last = ch.position; break }
                        last = ch.position
                    }
                    val dx = last.x - down.position.x
                    val dy = last.y - down.position.y
                    val threshold = 24.dp.toPx()
                    if (maxOf(abs(dx), abs(dy)) >= threshold) {
                        swipe(if (abs(dx) > abs(dy)) (if (dx > 0) Dir.RIGHT else Dir.LEFT) else (if (dy > 0) Dir.DOWN else Dir.UP))
                    } else {
                        val s = current
                        val cell = minOf(size.width.toFloat() / s.cols, size.height.toFloat() / s.rows)
                        val ox = (size.width - cell * s.cols) / 2
                        val oy = (size.height - cell * s.rows) / 2
                        val c = ((down.position.x - ox) / cell).toInt()
                        val r = ((down.position.y - oy) / cell).toInt()
                        if (r in 0 until s.rows && c in 0 until s.cols) tap(r, c)
                    }
                }
            },
    ) { drawConsole(screen) }
}

fun DrawScope.drawConsole(s: Screen) {
    val cell = minOf(size.width / s.cols, size.height / s.rows)
    val ox = (size.width - cell * s.cols) / 2
    val oy = (size.height - cell * s.rows) / 2
    fun at(r: Int, c: Int) = Offset(ox + c * cell, oy + r * cell)
    drawRect(Floor, Offset(ox, oy), Size(cell * s.cols, cell * s.rows))
    for (r in 0 until s.rows) for (c in 0 until s.cols) {
        val v = s.cells[r * s.cols + c]
        val o = at(r, c)
        when {
            v == 5 -> { // wall: raised slab
                drawRect(WallSide, o, Size(cell, cell))
                drawRoundRect(WallTop, o + Offset(cell * 0.06f, cell * 0.04f), Size(cell * 0.88f, cell * 0.78f), CornerRadius(cell * 0.12f))
            }
            v >= 0 -> drawRect(ArcPalette[v], o + Offset(0.5f, 0.5f), Size(cell - 1f, cell - 1f)) // paint
        }
    }
    val line = (cell * 0.04f).coerceIn(0.5f, 1.5f)
    for (r in 0..s.rows) drawLine(GridLine, Offset(ox, oy + r * cell), Offset(ox + s.cols * cell, oy + r * cell), line)
    for (c in 0..s.cols) drawLine(GridLine, Offset(ox + c * cell, oy), Offset(ox + c * cell, oy + s.rows * cell), line)
    s.exitRow?.let { r -> // gridlock exit: a gap in the right wall
        val o = at(r, s.cols)
        drawRect(ArcPalette[4], o + Offset(-cell * 0.08f, cell * 0.1f), Size(cell * 0.08f, cell * 0.8f))
    }
    for (sp in s.sprites) drawSprite(sp, at(sp.pos.r, sp.pos.c), cell)
}

private fun DrawScope.drawSprite(sp: Sprite, o: Offset, cell: Float) {
    val col = ArcPalette[sp.colour]
    val w = cell * sp.w
    val h = cell * sp.h
    when (sp.shape) {
        Shape.PLAYER, Shape.TWIN, Shape.BRUSH -> {
            val inset = cell * 0.14f
            drawRoundRect(col, o + Offset(inset, inset), Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * 0.2f))
            if (sp.shape == Shape.BRUSH) {
                drawRoundRect(Color.White, o + Offset(inset, inset), Size(cell - 2 * inset, cell - 2 * inset),
                    CornerRadius(cell * 0.2f), style = Stroke(cell * 0.07f))
            }
            val eyeY = o.y + cell * 0.42f
            val eyeR = cell * 0.06f
            val eyeDark = if (sp.colour == 1 || sp.colour == 9) Color.White else Eye
            drawCircle(eyeDark, eyeR, Offset(o.x + cell * 0.37f, eyeY))
            drawCircle(eyeDark, eyeR, Offset(o.x + cell * 0.63f, eyeY))
        }
        Shape.KEY -> {
            val cy = o.y + cell * 0.5f
            drawCircle(col, cell * 0.17f, Offset(o.x + cell * 0.32f, cy), style = Stroke(cell * 0.08f))
            drawRect(col, Offset(o.x + cell * 0.45f, cy - cell * 0.045f), Size(cell * 0.38f, cell * 0.09f))
            drawRect(col, Offset(o.x + cell * 0.7f, cy), Size(cell * 0.07f, cell * 0.16f))
        }
        Shape.DOOR -> {
            drawRect(col, o, Size(cell, cell))
            val bar = Color.Black.copy(alpha = 0.35f)
            for (k in 1..3) drawRect(bar, Offset(o.x, o.y + cell * k / 4f - cell * 0.03f), Size(cell, cell * 0.06f))
            drawCircle(Color.Black.copy(alpha = 0.6f), cell * 0.08f, Offset(o.x + cell * 0.5f, o.y + cell * 0.5f))
        }
        Shape.EXIT -> {
            drawRect(col, o + Offset(cell * 0.12f, cell * 0.12f), Size(cell * 0.76f, cell * 0.76f), style = Stroke(cell * 0.08f))
            drawRect(col, o + Offset(cell * 0.36f, cell * 0.36f), Size(cell * 0.28f, cell * 0.28f))
        }
        Shape.GOAL -> drawCircle(col, cell * 0.3f, o + Offset(cell / 2, cell / 2), style = Stroke(cell * 0.09f))
        Shape.BLOCK -> {
            val inset = cell * 0.08f
            drawRoundRect(col, o + Offset(inset, inset), Size(cell - 2 * inset, cell - 2 * inset), CornerRadius(cell * 0.12f))
            drawRoundRect(Color.White.copy(alpha = 0.25f), o + Offset(cell * 0.26f, cell * 0.26f), Size(cell * 0.48f, cell * 0.48f),
                CornerRadius(cell * 0.08f))
        }
        Shape.PAD -> {
            drawRect(col, o + Offset(cell * 0.12f, cell * 0.12f), Size(cell * 0.76f, cell * 0.76f), style = Stroke(cell * 0.1f))
            drawCircle(col, cell * 0.08f, o + Offset(cell / 2, cell / 2))
        }
        Shape.CAR, Shape.SELECTED -> {
            val inset = cell * 0.07f
            drawRoundRect(col, o + Offset(inset, inset), Size(w - 2 * inset, h - 2 * inset), CornerRadius(cell * 0.22f))
            val glass = Color.White.copy(alpha = 0.22f)
            if (sp.w >= sp.h) drawRoundRect(glass, o + Offset(w * 0.55f, cell * 0.22f), Size(w * 0.18f, cell * 0.56f), CornerRadius(cell * 0.08f))
            else drawRoundRect(glass, o + Offset(cell * 0.22f, h * 0.2f), Size(cell * 0.56f, h * 0.18f), CornerRadius(cell * 0.08f))
            if (sp.shape == Shape.SELECTED) {
                drawRoundRect(Color.White, o + Offset(inset, inset), Size(w - 2 * inset, h - 2 * inset), CornerRadius(cell * 0.22f),
                    style = Stroke(cell * 0.09f))
            }
        }
    }
}

/** Small read-only preview of a pattern (Trail's target picture). */
@Composable
fun PatternView(p: Pattern, modifier: Modifier = Modifier) {
    val desc = LocalStrings.current.targetPicture
    Canvas(modifier.aspectRatio(p.cols.toFloat() / p.rows).semantics { contentDescription = desc }) {
        val cell = minOf(size.width / p.cols, size.height / p.rows)
        drawRect(Floor, Offset.Zero, Size(cell * p.cols, cell * p.rows))
        for (r in 0 until p.rows) for (c in 0 until p.cols) {
            val v = p.cells[r * p.cols + c]
            if (v >= 0) drawRect(ArcPalette[v], Offset(c * cell + 0.5f, r * cell + 0.5f), Size(cell - 1f, cell - 1f))
        }
        drawRect(GridLine, Offset.Zero, Size(cell * p.cols, cell * p.rows), style = Stroke(1.5f))
    }
}

/** Keys the player carries, as small key glyphs. */
@Composable
fun Inventory(colours: List<Int>, modifier: Modifier = Modifier) {
    val st = LocalStrings.current
    val desc = st.keysHeld + ": " + colours.joinToString { st.colourNames[it] }
    Row(modifier.semantics { contentDescription = desc }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colours.forEach { c ->
            Canvas(Modifier.size(22.dp)) {
                drawSprite(Sprite(com.gumygam.arcabba.core.console.Pos(0, 0), Shape.KEY, c), Offset.Zero, size.minDimension)
            }
        }
    }
}

/** D-pad + A + restart. Always physical left-to-right. */
@Composable
fun HandheldControls(onDir: (Dir) -> Unit, onA: () -> Unit, onRestart: () -> Unit, modifier: Modifier = Modifier, pad: Dp = 54.dp) {
    val s = LocalStrings.current
    PhysicalLtr {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DirButton(Icons.Filled.ArrowDropUp, s.up, pad) { onDir(Dir.UP) }
                Row {
                    DirButton(Icons.AutoMirrored.Filled.ArrowLeft, s.left, pad) { onDir(Dir.LEFT) }
                    Box(Modifier.size(pad).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
                    DirButton(Icons.AutoMirrored.Filled.ArrowRight, s.right, pad) { onDir(Dir.RIGHT) }
                }
                DirButton(Icons.Filled.ArrowDropDown, s.down, pad) { onDir(Dir.DOWN) }
            }
            FilledTonalIconButton(onClick = onRestart, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.RestartAlt, s.restart)
            }
            FilledIconButton(
                onClick = onA,
                modifier = Modifier.size(pad * 1.35f).semantics { contentDescription = s.buttonA },
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ArcPalette[2], contentColor = Color.White),
            ) {
                Text("A", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            }
        }
    }
}

@Composable
private fun DirButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, size: Dp, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(size), shape = RoundedCornerShape(12.dp)) {
        Icon(icon, label, Modifier.size(size * 0.8f))
    }
}
