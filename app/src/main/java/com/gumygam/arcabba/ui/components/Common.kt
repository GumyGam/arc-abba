package com.gumygam.arcabba.ui.components

import kotlinx.coroutines.delay
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import com.gumygam.arcabba.ui.i18n.LocalStrings
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.ui.theme.ArcPalette
import com.gumygam.arcabba.ui.theme.LocalArcExtras
import kotlin.random.Random

/** Three stars. With [animate] they land one at a time with a small bounce (skipped under reduced motion). */
@Composable
fun Stars(count: Int, size: Dp = 14.dp, modifier: Modifier = Modifier, animate: Boolean = false) {
    val starsLabel = LocalStrings.current.starsOf(count)
    val extras = LocalArcExtras.current
    val bounce = animate && !reducedMotion()
    Row(modifier.semantics { contentDescription = starsLabel }, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(3) { i ->
            val k = remember { Animatable(if (bounce && i < count) 0f else 1f) }
            if (bounce && i < count) LaunchedEffect(Unit) {
                delay(150L + i * 190L)
                k.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
            }
            Icon(
                if (i < count) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (i < count) extras.star else extras.locked,
                modifier = Modifier.size(size).graphicsLayer { scaleX = k.value; scaleY = k.value },
            )
        }
    }
}

/** Clickable that sinks slightly while pressed and springs back. */
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val k by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "press")
    graphicsLayer { scaleX = k; scaleY = k }
        .clickable(interactionSource = source, indication = LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
}

/** True when the user turned animations off system-wide. */
@Composable
fun reducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** One-shot burst of ARC-coloured squares. Skipped entirely under reduced motion. */
@Composable
fun Confetti(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger == 0 || reducedMotion()) return
    val progress = remember(trigger) { Animatable(0f) }
    val parts = remember(trigger) {
        val rnd = Random(trigger)
        List(90) {
            floatArrayOf(
                rnd.nextFloat(), // x start (fraction)
                (rnd.nextFloat() - 0.5f) * 0.9f, // vx
                -0.6f - rnd.nextFloat() * 0.9f, // vy (up)
                rnd.nextInt(1, 10).toFloat(), // colour (skip black)
                6f + rnd.nextFloat() * 10f, // size px-ish
                rnd.nextFloat() * 360f, // spin
            )
        }
    }
    LaunchedEffect(trigger) { progress.animateTo(1f, tween(1700, easing = LinearEasing)) }
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            if (t >= 1f) return@Canvas
            for (p in parts) {
                val x = size.width * (p[0] + p[1] * t)
                val y = size.height * (0.55f + p[2] * t + 1.4f * t * t)
                val s = p[4] * density / 2
                val alpha = (1f - t).coerceIn(0f, 1f)
                drawRect(
                    ArcPalette[p[3].toInt()].copy(alpha = alpha),
                    topLeft = Offset(x, y),
                    size = Size(s, s),
                )
            }
        }
    }
}
