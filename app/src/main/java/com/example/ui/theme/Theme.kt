package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = DarkAgroRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF47161A),
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = DarkAgroGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF16351E),
    onSecondaryContainer = Color(0xFFC8F5CD),
    tertiary = DarkAgroGold,
    onTertiary = Color(0xFF18181B),
    tertiaryContainer = Color(0xFF3B2B11),
    onTertiaryContainer = Color(0xFFFFE5B8),
    background = DarkSlateBg,
    onBackground = AgroTextOnDark,
    surface = DarkSlateSurface,
    onSurface = AgroTextOnDark,
    surfaceVariant = DarkSlateSurface2,
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLow = DarkSlateSurfaceSoft,
    outline = DarkSlateBorder,
    outlineVariant = Color(0xFF2B2B33),
    error = Color(0xFFEF6B70),
    onError = Color(0xFF18181B)
)

val AgroShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun AgroRosterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = AgroShapes,
        content = content
    )
}
