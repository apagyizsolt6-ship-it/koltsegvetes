package hu.koltsegvetes.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import hu.koltsegvetes.app.util.HslColor

/** Kész színtémák. A [key] a beállítások közé kerül, ne nevezd át. */
enum class AppTheme(val key: String, val label: String, val main: Long, val band: Long) {
    PINE("pine", "Fenyő", 0xFF0E6B4A, 0xFFC9E6D5),
    SEA("sea", "Tenger", 0xFF1F5C99, 0xFFCFE0F2),
    PLUM("plum", "Szilva", 0xFF6B3A7D, 0xFFE8D8EE),
    BRICK("brick", "Tégla", 0xFF9C3B22, 0xFFF4DACF),
    GRAPHITE("graphite", "Grafit", 0xFF37474F, 0xFFD5DDE1),
    HONEY("honey", "Méz", 0xFF7A5600, 0xFFF3E2B3)
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.PINE }

@Composable
fun KoltsegvetesTheme(theme: AppTheme, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppTheme provides theme) {
        ThemeColors(content)
    }
}

/** A téma eredeti színei, akkor is, ha egy színezett felület felülírta őket. */
@Composable
fun ThemeColors(content: @Composable () -> Unit) {
    val theme = LocalAppTheme.current
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkScheme(theme) else lightScheme(theme),
        content = content
    )
}

/** A téma fő színének árnyalatából kevert, visszafogott szín. */
private fun AppTheme.tone(saturation: Float, lightness: Float): Color =
    Color(HslColor(HslColor.fromArgb(main).hue, saturation, lightness).toArgb())

private fun lightScheme(theme: AppTheme): ColorScheme {
    val ink = theme.tone(0.30f, 0.11f)
    val ground = theme.tone(0.16f, 0.955f)
    return lightColorScheme(
        primary = Color(theme.main),
        onPrimary = Color.White,
        primaryContainer = Color(theme.band),
        onPrimaryContainer = ink,
        secondary = Color(theme.main),
        secondaryContainer = Color(theme.band),
        onSecondaryContainer = ink,
        background = ground,
        onBackground = ink,
        surface = ground,
        onSurface = ink,
        surfaceVariant = theme.tone(0.16f, 0.915f),
        onSurfaceVariant = theme.tone(0.10f, 0.36f),
        surfaceTint = Color(theme.main),
        outline = theme.tone(0.08f, 0.48f),
        outlineVariant = theme.tone(0.14f, 0.88f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = ground,
        surfaceContainer = Color.White,
        surfaceContainerHigh = theme.tone(0.16f, 0.975f),
        surfaceContainerHighest = Color.White
    )
}

private fun darkScheme(theme: AppTheme): ColorScheme {
    val light = theme.tone(0.12f, 0.91f)
    val ground = theme.tone(0.14f, 0.075f)
    val accent = theme.tone(0.42f, 0.70f)
    val band = theme.tone(0.32f, 0.24f)
    return darkColorScheme(
        primary = accent,
        onPrimary = ground,
        primaryContainer = band,
        onPrimaryContainer = light,
        secondary = accent,
        secondaryContainer = band,
        onSecondaryContainer = light,
        background = ground,
        onBackground = light,
        surface = ground,
        onSurface = light,
        surfaceVariant = theme.tone(0.12f, 0.20f),
        onSurfaceVariant = theme.tone(0.08f, 0.72f),
        surfaceTint = accent,
        outline = theme.tone(0.08f, 0.55f),
        outlineVariant = theme.tone(0.10f, 0.22f),
        surfaceContainerLowest = theme.tone(0.14f, 0.05f),
        surfaceContainerLow = ground,
        surfaceContainer = theme.tone(0.12f, 0.12f),
        surfaceContainerHigh = theme.tone(0.12f, 0.15f),
        surfaceContainerHighest = theme.tone(0.12f, 0.12f)
    )
}
