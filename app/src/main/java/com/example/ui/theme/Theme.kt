package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ZenoTokens(
    val bg: Color = ZenoWhite,
    val surface: Color = ZenoSurface,
    val surfaceVariant: Color = ZenoSurfaceVariant,
    val border: Color = ZenoOutline,
    val green: Color = ZenoGreen,
    val greenBright: Color = ZenoGreenBright,
    val greenSoft: Color = ZenoGreenSoft,
    val textPrimary: Color = ZenoTextPrimary,
    val textSecondary: Color = ZenoTextSecondary,
    val blue: Color = ZenoBlue,
    val blueSoft: Color = ZenoBlueSoft,
    val yellow: Color = ZenoYellow,
    val amber: Color = ZenoAmber,
    val amberSoft: Color = ZenoAmberSoft,
    val red: Color = ZenoRed,
    val redSoft: Color = ZenoRedSoft,
    val purple: Color = ZenoPurple,
    val purpleSoft: Color = ZenoPurpleSoft,
    val splashDeep: Color = ZenoSplashDeep,
    val splashTeal: Color = ZenoSplashTeal,
    val mintGlow: Color = ZenoMintGlow,
    val aquaGlow: Color = ZenoAquaGlow
)

val LocalZenoTokens = staticCompositionLocalOf { ZenoTokens() }

private val ZenoLightColorScheme = lightColorScheme(
    primary = ZenoGreen,
    onPrimary = Color.White,
    primaryContainer = ZenoGreenSoft,
    onPrimaryContainer = ZenoGreenDark,
    secondary = ZenoGreenBright,
    onSecondary = Color.White,
    secondaryContainer = ZenoGreenSoft,
    onSecondaryContainer = ZenoGreenDark,
    tertiary = ZenoBlue,
    onTertiary = Color.White,
    background = ZenoWhite,
    onBackground = ZenoTextPrimary,
    surface = ZenoWhite,
    onSurface = ZenoTextPrimary,
    surfaceVariant = ZenoSurface,
    onSurfaceVariant = ZenoTextSecondary,
    outline = ZenoOutline,
    error = ZenoRed,
    onError = Color.White
)

object ZenoTheme {
    val tokens: ZenoTokens
        @Composable
        get() = LocalZenoTokens.current
}

@Composable
fun ZenoStoreTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalZenoTokens provides ZenoTokens()) {
        MaterialTheme(
            colorScheme = ZenoLightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
