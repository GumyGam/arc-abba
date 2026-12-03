package com.gumygam.arcabba.ui.components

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
    Canvas(
        modifier
            .aspectRatio(grid.cols.toFloat() / grid.rows)
            .semantics { contentDescription = desc },
    ) { drawGrid(grid, extras.gridLine, extras.gridFrame) }
}

private fun DrawScope.drawGrid(grid: Grid, line: androidx.compose.ui.graphics.Color, frame: androidx.compose.ui.graphics.Color) {
    val cell = minOf(size.width / grid.cols, size.height / grid.rows)
    val w = cell * grid.cols
    val h = cell * grid.rows
    val ox = (size.width - w) / 2
    val oy = (size.height - h) / 2
    for (r in 0 until grid.rows) for (c in 0 until grid.cols) {
        drawRect(ArcPalette[grid[r, c]], Offset(ox + c * cell, oy + r * cell), Size(cell + 0.5f, cell + 0.5f))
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
) {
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
            drawGrid(grid, extras.gridLine, extras.gridFrame)
        }
    }
}

val GridCorner = 6.dp
