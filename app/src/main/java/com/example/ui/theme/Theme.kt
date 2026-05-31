package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val JarvisColorScheme = darkColorScheme(
    primary = PrimaryDark,
    secondary = SecondaryDark,
    tertiary = TertiaryDark,
    background = BackgroundDark,
    surface = SurfaceDark,
    onBackground = TextCyber,
    onSurface = TextCyber,
    primaryContainer = Color(0x3300F0FF),
    secondaryContainer = Color(0x2200838F),
    surfaceVariant = Color(0xFF111C30)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force Dark Theme for JARVIS experience
    dynamicColor: Boolean = false, // Disable dynamic colors for intentional holographic aesthetic
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = Typography,
        content = content
    )
}
