package com.leekcalc.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val VertOk = Color(0xFF7BD88F)
val OrangeAAmeliorer = Color(0xFFFFB454)
val GrisAConstruire = Color(0xFFB4BAB5)

private val Couleurs = darkColorScheme(
    primary = Color(0xFF9BE08A),
    onPrimary = Color(0xFF0B2A0A),
    secondaryContainer = Color(0xFF2F5130),
    onSecondaryContainer = Color(0xFFDDF7D6),
    background = Color(0xFF101612),
    onBackground = Color(0xFFF1F5F1),
    surface = Color(0xFF101612),
    onSurface = Color(0xFFF1F5F1),
    surfaceVariant = Color(0xFF223027),
    onSurfaceVariant = Color(0xFFC9D3CB),
    outline = Color(0xFF6C7A70),
)

@Composable
fun LeekCalcTheme(contenu: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Couleurs, content = contenu)
}
