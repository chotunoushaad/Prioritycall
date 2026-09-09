package com.prioritycall.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── Palette ────────────────────────────────────────────────────────────────
// Ocean-blue / teal — chosen to convey trust and safety for a calling app.
private val Blue700  = Color(0xFF0059B3)
private val Blue500  = Color(0xFF0077E6)
private val Blue100  = Color(0xFFD6EAFF)
private val Teal600  = Color(0xFF00796B)
private val Amber600 = Color(0xFFFFB300)
private val Red600   = Color(0xFFD32F2F)
private val Gray50   = Color(0xFFF8FAFB)
private val Gray200  = Color(0xFFE0E7EF)
private val Gray800  = Color(0xFF1A2332)

private val LightColors = lightColorScheme(
    primary          = Blue500,
    onPrimary        = Color.White,
    primaryContainer = Blue100,
    onPrimaryContainer = Blue700,
    secondary        = Teal600,
    onSecondary      = Color.White,
    tertiary         = Amber600,
    error            = Red600,
    onError          = Color.White,
    background       = Gray50,
    onBackground     = Gray800,
    surface          = Color.White,
    onSurface        = Gray800,
    surfaceVariant   = Gray200,
    outline          = Color(0xFFBBCBDB)
)

@Composable
fun PriorityCallTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content     = content
    )
}
