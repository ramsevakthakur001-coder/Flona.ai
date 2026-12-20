package com.flona.ai.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.flona.ai.ui.theme.NeonBlue
import com.flona.ai.ui.theme.NeonPurple

/** Animated FLONA avatar: breathing glow, spinning ring, blinking eyes, and lips that move while she speaks. */
@Composable
fun FlonaAvatar(speaking: Boolean, listening: Boolean, modifier: Modifier = Modifier.size(260.dp)) {
    val t = rememberInfiniteTransition(label = "avatar")
    val breathe by t.animateFloat(
        0.96f, 1.04f,
        infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe"
    )
    val spin by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(if (listening) 3000 else 9000, easing = LinearEasing)), label = "spin"
    )
    val blink by t.animateFloat(
        1f, 0.1f, infiniteRepeatable(tween(180, delayMillis = 3200), RepeatMode.Reverse), label = "blink"
    )
    val mouth by t.animateFloat(
        0.08f, if (speaking) 0.42f else 0.14f,
        infiniteRepeatable(tween(if (speaking) 150 else 900), RepeatMode.Reverse), label = "mouth"
    )

    Canvas(modifier.scale(breathe)) {
        val c = center
        val r = size.minDimension / 3f
        val glow = if (listening) 0.9f else 0.5f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(NeonPurple.copy(alpha = glow * 0.6f), NeonBlue.copy(alpha = 0.15f), Color.Transparent),
                center = c, radius = r * 2.2f
            ),
            radius = r * 2.2f, center = c
        )

        rotate(spin, pivot = c) {
            drawArc(
                brush = Brush.sweepGradient(listOf(NeonBlue, NeonPurple, NeonBlue), c),
                startAngle = 0f, sweepAngle = 280f, useCenter = false,
                topLeft = Offset(c.x - r * 1.35f, c.y - r * 1.35f),
                size = Size(r * 2.7f, r * 2.7f),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
        }

        // Hair (back layer), face, then features
        drawCircle(
            brush = Brush.linearGradient(listOf(NeonPurple, Color(0xFF4B1FA0))),
            radius = r * 1.12f, center = Offset(c.x, c.y - r * 0.1f)
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFF3A2A66), Color(0xFF162A52))),
            radius = r, center = c
        )

        val eyeY = c.y - r * 0.12f
        val eyeH = r * 0.18f * blink
        listOf(-0.42f, 0.42f).forEach { dx ->
            drawOval(
                color = NeonBlue,
                topLeft = Offset(c.x + dx * r - r * 0.12f, eyeY - eyeH / 2),
                size = Size(r * 0.24f, eyeH)
            )
        }

        drawOval(
            color = Color(0xFFFF7AC8),
            topLeft = Offset(c.x - r * 0.18f, c.y + r * 0.38f),
            size = Size(r * 0.36f, r * mouth)
        )
    }
}
