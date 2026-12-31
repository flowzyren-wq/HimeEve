package com.himeeve.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HimeEveLightColorScheme = lightColorScheme(
    primary = Color(0xFFFE6F01),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFF6EE),
    onPrimaryContainer = Color(0xFF14161A),
    secondary = Color(0xFFF02D2C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFECEC),
    onSecondaryContainer = Color(0xFF7A0D0D),
    tertiary = Color(0xFFFEB800),
    onTertiary = Color(0xFF14161A),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF14161A),
    surface = Color.White,
    onSurface = Color(0xFF14161A),
    surfaceVariant = Color(0xFFF1F3F7),
    onSurfaceVariant = Color(0xFF5E6573),
    outline = Color(0xFFE5E8EE),
    outlineVariant = Color(0xFFECEFF4),
    error = Color(0xFFF02D2C),
    onError = Color.White
)

val HimeEveExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HimeEveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HimeEveLightColorScheme,
        shapes = HimeEveExpressiveShapes,
        typography = Typography,
        content = content
    )
}
