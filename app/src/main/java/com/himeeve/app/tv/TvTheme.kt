package com.himeeve.app.tv

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HimeEveTvColors = lightColorScheme(
    primary = Color(0xFFFE6F01),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF0E3),
    onPrimaryContainer = Color(0xFF15171A),
    inversePrimary = Color(0xFFFE6F01),
    secondary = Color(0xFFF02D2C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F2F5),
    onSecondaryContainer = Color(0xFF15171A),
    tertiary = Color(0xFFFEB800),
    onTertiary = Color(0xFF1E1400),
    tertiaryContainer = Color(0xFFFFF4CC),
    onTertiaryContainer = Color(0xFF1E1400),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF15171A),
    surface = Color.White,
    onSurface = Color(0xFF15171A),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF59606C),
    outline = Color(0xFFE1E4EA),
    outlineVariant = Color(0xFFEAEDF2)
)

@Composable
fun HimeEveTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HimeEveTvColors,
        content = content
    )
}
