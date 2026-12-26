package com.desiigna.statement.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Live paper background, ported technique from tumbil's `LiveBackground`:
 * slow infinite drift, soft radial washes, fine drifting flecks, and a frozen
 * frame when system animations are off. Recoloured to the Pirax paper palette.
 */
@Composable
fun LivePaperBackground(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val animated = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val transition = rememberInfiniteTransition(label = "live-paper")
    val driftState by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 60_000, easing = LinearEasing)),
        label = "drift",
    )
    val drift = if (animated) driftState else 0.3f
    val base = PiraxColors.Paper
    val ember = PiraxColors.Accent
    val ink = PiraxColors.Ink

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(0f to base, 0.55f to PiraxColors.SurfaceMuted, 1f to base))
        val ax = w * (0.78f - drift * 0.10f)
        val ay = h * (0.16f + drift * 0.05f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ember.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(ax, ay),
                radius = w * 0.60f,
            ),
            radius = w * 0.60f,
            center = Offset(ax, ay),
        )
        val bx = w * (0.14f + drift * 0.08f)
        val by = h * (0.78f - drift * 0.04f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ink.copy(alpha = 0.05f), Color.Transparent),
                center = Offset(bx, by),
                radius = w * 0.55f,
            ),
            radius = w * 0.55f,
            center = Offset(bx, by),
        )
        val cx = w * (0.55f - drift * 0.06f)
        val cy = h * (0.42f + drift * 0.03f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ember.copy(alpha = 0.05f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.35f,
            ),
            radius = w * 0.35f,
            center = Offset(cx, cy),
        )
        for (index in 0 until 32) {
            val x = (((index * 37) % 100) / 100f + drift * 0.05f) % 1f * w
            val y = ((index * 53) % 100) / 100f * h
            drawCircle(color = ink, radius = 1.2f, center = Offset(x, y), alpha = 0.08f)
        }
    }
}
