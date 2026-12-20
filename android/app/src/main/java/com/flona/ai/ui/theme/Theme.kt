package com.flona.ai.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

val NeonPurple = Color(0xFFB36BFF)
val NeonBlue = Color(0xFF3DD6FF)
val DeepSpace = Color(0xFF0A0718)
val GlassWhite = Color(0x1AFFFFFF)

private val NeonScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.Black,
    secondary = NeonBlue,
    background = DeepSpace,
    onBackground = Color.White,
    surface = Color(0xFF130C2A),
    onSurface = Color.White,
    primaryContainer = Color(0xFF2A1B4D),
    error = Color(0xFFFF5C7A)
)

private val SoftScheme = lightColorScheme(
    primary = Color(0xFF7A3FE0),
    onPrimary = Color.White,
    secondary = Color(0xFF0E9BD6),
    background = Color(0xFFF7F4FF),
    onBackground = Color(0xFF1A1433),
    surface = Color.White,
    onSurface = Color(0xFF1A1433)
)

@Composable
fun FlonaTheme(light: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (light) SoftScheme else NeonScheme, content = content)
}

/** Frosted-glass card look used across screens. */
fun Modifier.glass(): Modifier = this
    .clip(RoundedCornerShape(24.dp))
    .background(GlassWhite)
    .border(1.dp, Brush.linearGradient(listOf(NeonPurple.copy(alpha = 0.6f), NeonBlue.copy(alpha = 0.2f))), RoundedCornerShape(24.dp))
