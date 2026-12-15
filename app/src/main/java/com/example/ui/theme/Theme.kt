package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightMinikColorScheme = lightColorScheme(
    primary = MinikTurquoise,
    onPrimary = Color.White,
    primaryContainer = MinikTurquoiseContainer,
    onPrimaryContainer = MinikTurquoiseDark,
    secondary = SunnyAmber,
    onSecondary = InkSlate,
    secondaryContainer = SunnyAmberContainer,
    onSecondaryContainer = SunnyAmberDark,
    tertiary = CoralJoy,
    onTertiary = Color.White,
    tertiaryContainer = CoralJoyContainer,
    onTertiaryContainer = CoralJoyDark,
    background = StorybookCream,
    onBackground = InkSlate,
    surface = CloudWhite,
    onSurface = InkSlate,
    surfaceVariant = WarmSand,
    onSurfaceVariant = SoftSlate,
    outline = OutlineWarm,
    outlineVariant = OutlineWarm
)

private val DarkMinikColorScheme = darkColorScheme(
    primary = MinikTurquoise,
    onPrimary = Color.White,
    primaryContainer = MinikTurquoiseDark,
    onPrimaryContainer = MinikTurquoiseContainer,
    secondary = SunnyAmber,
    onSecondary = InkSlate,
    secondaryContainer = SunnyAmberDark,
    onSecondaryContainer = SunnyAmberContainer,
    tertiary = CoralJoy,
    onTertiary = Color.White,
    background = TwilightBackground,
    onBackground = TwilightOnSurface,
    surface = TwilightSurface,
    onSurface = TwilightOnSurface,
    surfaceVariant = Color(0xFF263447),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155)
)

val MinikShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MinikZekaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkMinikColorScheme else LightMinikColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MinikTypography,
        shapes = MinikShapes,
        content = content
    )
}
