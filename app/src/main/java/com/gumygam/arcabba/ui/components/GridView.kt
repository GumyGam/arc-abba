package com.gumygam.arcabba.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import com.gumygam.arcabba.ui.i18n.LocalStrings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.core.Grid
import com.gumygam.arcabba.ui.theme.ArcPalette
import com.gumygam.arcabba.ui.theme.LocalArcExtras

/** Read-only grid thumbnail, sized to the grid's aspect ratio. */
@Composable
fun GridPreview(grid: Grid, modifier: Modifier = Modifier, label: String = "grid") {
    val desc = LocalStrings.current.gridDescription(label, grid.rows, grid.cols)
    val extras = LocalArcExtras.current
    val style = LocalGridStyle.current
    Canvas(
        modifier
            .aspectRatio(grid.cols.toFloat() / grid.rows)
            .semantics { contentDescription = desc },
    ) { drawGrid(grid, extras.gridLine, extras.gridFrame, style) }
}

/** How grids are drawn: shape symbols on colours (accessibility) and an optional highlighted colour. */
data class GridStyle(val symbols: Boolean = true, val focus: Int? = null)

val LocalGridStyle = compositionLocalOf { GridStyle() }

private val LIGHT_COLOURS = setOf(3, 4, 5, 7, 8)
private val DimBase = Color(0xFF101114)
private const val POP_NS = 170_000_000L

/** One cell's pop animation: starts [delayNs] after [t0] (set on the first frame), drawn over [old]. */
private class Pop(val delayNs: Long, val old: Int) { var t0: Long = -1 }

/**
 * A distinct shape per colour, so colour is never the only clue. Black (0) has none.
 * Drawn with lines and circles only: no allocation per cell.
 */
fun DrawScope.drawGlyph(colour: Int, topLeft: Offset, cell: Float) {
    if (colour == 0) return
    val tone = if (colour in LIGHT_COLOURS) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.72f)
    val cx = topLeft.x + cell / 2
    val cy = topLeft.y + cell / 2
    val g = minOf(cell, 30.dp.toPx()) // keep symbols small and light on big cells
    val r = g * 0.22f
    val w = (g * 0.09f).coerceAtLeast(1f)
    when (colour) {
        1 -> drawCircle(tone, r * 0.7f, Offset(cx, cy))                                   // blue: dot
        2 -> {                                                                             // red: cross
            drawLine(tone, Offset(cx - r, cy - r), Offset(cx + r, cy + r), w)
            drawLine(tone, Offset(cx - r, cy + r), Offset(cx + r, cy - r), w)
        }
        3 -> {                                                                             // green: triangle
            val a = Offset(cx, cy - r); val b = Offset(cx - r, cy + r * 0.8f); val c = Offset(cx + r, cy + r * 0.8f)
            drawLine(tone, a, b, w); drawLine(tone, b, c, w); drawLine(tone, c, a, w)
        }
        4 -> drawCircle(tone, r, Offset(cx, cy), style = Stroke(w))                       // yellow: ring
        5 -> drawLine(tone, Offset(cx - r, cy), Offset(cx + r, cy), w)                    // grey: horizontal bar
        6 -> {                                                                             // magenta: plus
            drawLine(tone, Offset(cx - r, cy), Offset(cx + r, cy), w)
            drawLine(tone, Offset(cx, cy - r), Offset(cx, cy + r), w)
        }
        7 -> {                                                                             // orange: diamond
            val t = Offset(cx, cy - r); val rt = Offset(cx + r, cy); val bt = Offset(cx, cy + r); val l = Offset(cx - r, cy)
            drawLine(tone, t, rt, w); drawLine(tone, rt, bt, w); drawLine(tone, bt, l, w); drawLine(tone, l, t, w)
        }
        8 -> drawLine(tone, Offset(cx, cy - r), Offset(cx, cy + r), w)                    // sky: vertical bar
        9 -> drawRect(tone, Offset(cx - r * 0.8f, cy - r * 0.8f), Size(r * 1.6f, r * 1.6f), style = Stroke(w)) // maroon: square
    }
}

private fun DrawScope.drawGrid(
    grid: Grid, line: Color, frame: Color, style: GridStyle,
    pops: Map<Int, Pop>? = null, now: Long = 0L,
) {
    val cell = minOf(size.width / grid.cols, size.height / grid.rows)
    val w = cell * grid.cols
    val h = cell * grid.rows
    val ox = (size.width - w) / 2
    val oy = (size.height - h) / 2
    val glyphs = style.symbols && cell >= 14f
    fun tint(v: Int): Color = if (style.focus != null && v != style.focus) ArcPalette[v].copy(alpha = 0.18f) else ArcPalette[v]
    if (style.focus != null) drawRect(DimBase, Offset(ox, oy), Size(w, h))
    for (r in 0 until grid.rows) for (c in 0 until grid.cols) {
        val v = grid[r, c]
        val o = Offset(ox + c * cell, oy + r * cell)
        val pop = pops?.get(r * grid.cols + c)
        val e = if (pop == null || pop.t0 < 0) -1L else now - pop.t0 - pop.delayNs
        if (pop != null && e < POP_NS) {
            drawRect(tint(pop.old), o, Size(cell + 0.5f, cell + 0.5f))
            if (e >= 0) { // new colour pops in: 0.55 -> 1.12 -> 1
                val p = e.toFloat() / POP_NS
                val k = if (p < 0.6f) 0.55f + (1.12f - 0.55f) * (p / 0.6f) else 1.12f - 0.12f * ((p - 0.6f) / 0.4f)
                val side = cell * k
                drawRect(tint(v), Offset(o.x + (cell - side) / 2, o.y + (cell - side) / 2), Size(side, side))
            }
            continue
        }
        drawRect(tint(v), o, Size(cell + 0.5f, cell + 0.5f))
        if (glyphs && (style.focus == null || v == style.focus)) drawGlyph(v, o, cell)
    }
    if (cell >= 6f) {
        val sw = (cell * 0.06f).coerceIn(0.6f, 1.5f)
        for (r in 1 until grid.rows) drawLine(line, Offset(ox, oy + r * cell), Offset(ox + w, oy + r * cell), sw)
        for (c in 1 until grid.cols) drawLine(line, Offset(ox + c * cell, oy), Offset(ox + c * cell, oy + h), sw)
    }
    drawRect(frame, Offset(ox, oy), Size(w, h), style = Stroke(1.5f))
}

/**
 * Editable grid. One finger paints, two fingers pinch-zoom and pan.
 * Pencil paints immediately and [onCancel] reverts the stroke if a second
 * finger turns the gesture into a pinch. Tap tools (fill, picker) fire [onTap]
 * on release only, so a pinch never triggers them.
 */
@Composable
fun EditableGrid(
    grid: Grid,
    paintsImmediately: Boolean,
    onTouch: (Int, Int) -> Unit,
    onDrag: (Int, Int) -> Unit,
    onRelease: () -> Unit,
    onCancel: () -> Unit,
    onTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Changes when the puzzle is solved: plays a top-to-bottom wave over the whole grid. */
    celebrate: Int = 0,
) {
    val style = LocalGridStyle.current
    val calm = reducedMotion()
    // ---- cell pop / fill ripple / solve wave. Animated values are read only in the draw phase.
    val pops = remember { HashMap<Int, Pop>() }
    val frame = remember { mutableLongStateOf(0L) }
    var animating by remember { mutableStateOf(false) }
    val prev = remember { arrayOfNulls<Grid>(1) }
    val origin = remember { intArrayOf(0, 0) }
    if (prev[0] !== grid) {
        val old = prev[0]
        prev[0] = grid
        if (!calm && old != null && old.rows == grid.rows && old.cols == grid.cols) {
            var changed = 0
            for (r in 0 until grid.rows) for (c in 0 until grid.cols) if (old[r, c] != grid[r, c]) changed++
            if (changed > 0) {
                val ripple = changed > 2 // fill, clear, copy: spread outwards from the touched cell
                for (r in 0 until grid.rows) for (c in 0 until grid.cols) if (old[r, c] != grid[r, c]) {
                    val d = if (ripple) kotlin.math.abs(r - origin[0]) + kotlin.math.abs(c - origin[1]) else 0
                    pops[r * grid.cols + c] = Pop(minOf(d * 14_000_000L, 350_000_000L), old[r, c])
                }
                animating = true
            }
        } else pops.clear()
    }
    LaunchedEffect(celebrate) {
        if (celebrate > 0 && !calm) {
            for (r in 0 until grid.rows) for (c in 0 until grid.cols) pops[r * grid.cols + c] = Pop(r * 28_000_000L, grid[r, c])
            animating = true
        }
    }
    LaunchedEffect(animating) {
        while (animating) {
            withFrameNanos { t ->
                val it = pops.values.iterator()
                while (it.hasNext()) { val p = it.next(); if (p.t0 < 0) p.t0 = t else if (t - p.t0 - p.delayNs >= POP_NS) it.remove() }
                frame.longValue = t
                if (pops.isEmpty()) animating = false
            }
        }
    }
    val answerDesc = LocalStrings.current.answerGrid(grid.rows, grid.cols)
    val extras = LocalArcExtras.current
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(Size.Zero) }
    val currentGrid by rememberUpdatedState(grid)
    val immediate by rememberUpdatedState(paintsImmediately)
    val touchCb by rememberUpdatedState(onTouch)
    val dragCb by rememberUpdatedState(onDrag)
    val releaseCb by rememberUpdatedState(onRelease)
    val cancelCb by rememberUpdatedState(onCancel)
    val tapCb by rememberUpdatedState(onTap)

    fun hit(p: Offset): Pair<Int, Int>? {
        val g = currentGrid
        if (boxSize == Size.Zero) return null
        val centre = Offset(boxSize.width / 2, boxSize.height / 2)
        val local = (p - centre - pan) / scale + centre
        val cell = minOf(boxSize.width / g.cols, boxSize.height / g.rows)
        val ox = (boxSize.width - cell * g.cols) / 2
        val oy = (boxSize.height - cell * g.rows) / 2
        if (local.x < ox || local.y < oy) return null
        val c = ((local.x - ox) / cell).toInt()
        val r = ((local.y - oy) / cell).toInt()
        if (r !in 0 until g.rows || c !in 0 until g.cols) return null
        origin[0] = r; origin[1] = c
        return r to c
    }

    Box(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var pinching = false
                var started = false
                val first = hit(down.position)
                var last = first
                if (immediate && first != null) { touchCb(first.first, first.second); started = true }
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break
                    if (pressed.size >= 2) {
                        if (!pinching && started) cancelCb()
                        pinching = true
                        scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                        pan = if (scale == 1f) Offset.Zero else pan + event.calculatePan()
                        event.changes.forEach { it.consume() }
                        continue
                    }
                    if (pinching || !immediate) continue
                    val ch = pressed.first()
                    if (ch.positionChange() != Offset.Zero) {
                        val h = hit(ch.position)
                        if (h != null && h != last) {
                            if (!started) { touchCb(h.first, h.second); started = true } else dragCb(h.first, h.second)
                            last = h
                        }
                        ch.consume()
                    }
                }
                if (!pinching) {
                    if (immediate) { if (started) releaseCb() } else first?.let { tapCb(it.first, it.second) }
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale; scaleY = scale
                    translationX = pan.x; translationY = pan.y
                }
                .semantics { contentDescription = answerDesc },
        ) {
            boxSize = size
            drawGrid(grid, extras.gridLine, extras.gridFrame, style, pops, frame.longValue)
        }
    }
}

val GridCorner = 6.dp
