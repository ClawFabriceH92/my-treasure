package com.treasuremy.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NeonGreen = Color(0xFF39FF7A)
val AnthraciteBackground = Color(0xFF0B0F0D)
val AnthraciteSurface = Color(0xFF141B17)
val OnDark = Color(0xFFE6F2EA)

private val TreasureMyColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = Color.Black,
    secondary = NeonGreen,
    background = AnthraciteBackground,
    surface = AnthraciteSurface,
    onBackground = OnDark,
    onSurface = OnDark
)

@Composable
fun TreasureMyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TreasureMyColorScheme,
        typography = TreasureMyTypography,
        content = content
    )
}
