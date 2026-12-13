package com.chronocraft.clockwidget.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AuroraDarkColorScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = DarkInk,
    tertiary = tertiaryDark,
    onTertiary = Color.White,
    background = backgroundDark,
    onBackground = Color(0xFFF5F7FC),
    surface = surfaceDark,
    onSurface = Color(0xFFF5F7FC),
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = Color(0xFFA2A8BE),
    outline = Color(0xFF34394E)
)

@Composable
fun ChronoCraftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuroraDarkColorScheme,
        typography = Typography,
        content = content
    )
}
