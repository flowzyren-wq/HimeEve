package com.himeeve.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HimeEveLightColorScheme = lightColorScheme(
    primary = Color(0xFFFE6F01),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF0E3),
    onPrimaryContainer = Color(0xFF15171A),
    secondary = Color(0xFFF02D2C),
    onSecondary = Color.White,
    tertiary = Color(0xFFFEB800),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF15171A),
    surface = Color.White,
    onSurface = Color(0xFF15171A),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF717782),
    outline = Color(0xFFE1E4EA)
)

@Composable
fun HimeEveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HimeEveLightColorScheme,
        typography = Typography,
        content = content
    )
}
