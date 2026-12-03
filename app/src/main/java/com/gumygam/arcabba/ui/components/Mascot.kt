package com.gumygam.arcabba.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.ui.theme.ArcPalette

enum class Mood { IDLE, HAPPY, SAD }

/**
 * Abba, the app's character: one grid cell with eyes (the same body as the Console player). It blinks, bounces
 * when happy and squints when sad. Decorative only, so it has no content description; still under reduced motion.
 */
@Composable
fun Abba(mood: Mood = Mood.IDLE, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val calm = reducedMotion()
    val t = rememberInfiniteTransition(label = "abba")
    val blink by t.animateFloat(
        1f, 1f,
        infiniteRepeatable(keyframes { durationMillis = 3600; 1f at 0; 1f at 3300; 0.1f at 3420; 1f at 3540 }),
        label = "blink",
    )
    val hop by t.animateFloat(0f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "hop")
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val lift = if (mood == Mood.HAPPY && !calm) -s * 0.1f * hop else 0f
        val inset = s * 0.1f
        drawRoundRect(ArcPalette[8], Offset(inset, inset + lift + s * 0.05f), Size(s - 2 * inset, s - 2 * inset), CornerRadius(s * 0.22f))
        val eyeY = s * 0.47f + lift
        val open = if (calm) 1f else blink
        val dark = Color(0xFF07080B)
        for (x in listOf(0.36f, 0.64f)) {
            when (mood) {
                Mood.SAD -> drawLine(dark, Offset(s * (x - 0.07f), eyeY), Offset(s * (x + 0.07f), eyeY), s * 0.05f, StrokeCap.Round)
                else -> drawOval(dark, Offset(s * (x - 0.06f), eyeY - s * 0.07f * open), Size(s * 0.12f, s * 0.14f * open))
            }
        }
        if (mood == Mood.HAPPY) { // small smile
            drawArc(dark, 20f, 140f, false, Offset(s * 0.4f, eyeY + s * 0.06f), Size(s * 0.2f, s * 0.14f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(s * 0.04f, cap = StrokeCap.Round))
        }
    }
}
