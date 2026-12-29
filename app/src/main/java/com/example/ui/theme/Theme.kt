package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SandipTokens(
    val isDark: Boolean,
    val bgDeep: Color,
    val panel: Color,
    val panelElevated: Color,
    val border: Color,
    val cyan: Color,
    val blue: Color,
    val violet: Color,
    val magenta: Color,
    val gold: Color,
    val emerald: Color,
    val rose: Color,
    val amber: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val danger: Color
) {
    val rainbowSpectrum: List<Color>
        get() = listOf(cyan, blue, violet, magenta, rose, amber, gold, emerald)
}

private val DarkTokens = SandipTokens(
    isDark = true,
    bgDeep = SandipBgDark,
    panel = SandipPanelDark,
    panelElevated = SandipPanelElevatedDark,
    border = SandipLineDark,
    cyan = SandipCyan,
    blue = SandipBlue,
    violet = SandipViolet,
    magenta = SandipMagenta,
    gold = SandipGold,
    emerald = SandipEmerald,
    rose = SandipRose,
    amber = SandipAmber,
    textPrimary = SandipTextDark,
    textMuted = SandipMutedDark,
    danger = SandipErrorRed
)

private val LightTokens = SandipTokens(
    isDark = false,
    bgDeep = SandipBgLight,
    panel = SandipPanelLight,
    panelElevated = SandipPanelElevatedLight,
    border = SandipLineLight,
    cyan = Color(0xFF00A8C6),
    blue = Color(0xFF3B5BDB),
    violet = Color(0xFF7C3AED),
    magenta = Color(0xFFE0188F),
    gold = Color(0xFFF59F00),
    emerald = Color(0xFF0CA678),
    rose = Color(0xFFE6396B),
    amber = Color(0xFFF76707),
    textPrimary = SandipTextLight,
    textMuted = SandipMutedLight,
    danger = Color(0xFFE03131)
)

val LocalSandipTokens = staticCompositionLocalOf { DarkTokens }

private val DarkColorScheme = darkColorScheme(
    primary = SandipViolet,
    onPrimary = Color.White,
    primaryContainer = SandipPanelElevatedDark,
    onPrimaryContainer = SandipTextDark,
    secondary = SandipCyan,
    onSecondary = SandipBgDark,
    tertiary = SandipMagenta,
    onTertiary = Color.White,
    background = SandipBgDark,
    onBackground = SandipTextDark,
    surface = SandipPanelDark,
    onSurface = SandipTextDark,
    surfaceVariant = SandipPanelElevatedDark,
    onSurfaceVariant = SandipMutedDark,
    outline = SandipLineDark,
    error = SandipErrorRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECE0FF),
    onPrimaryContainer = SandipTextLight,
    secondary = Color(0xFF00A8C6),
    onSecondary = Color.White,
    tertiary = Color(0xFFE0188F),
    onTertiary = Color.White,
    background = SandipBgLight,
    onBackground = SandipTextLight,
    surface = SandipPanelLight,
    onSurface = SandipTextLight,
    surfaceVariant = SandipPanelElevatedLight,
    onSurfaceVariant = SandipMutedLight,
    outline = SandipLineLight,
    error = Color(0xFFE03131),
    onError = Color.White
)

object SandipTheme {
    val tokens: SandipTokens
        @Composable
        get() = LocalSandipTokens.current
}

@Composable
fun SandipAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val tokens = if (darkTheme) DarkTokens else LightTokens

    CompositionLocalProvider(LocalSandipTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
