package co.freellm.freeaikeys.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF04281A),
    primaryContainer = Color(0xFF0B4A37),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF7DB2FF),
    onSecondary = Color(0xFF04203F),
    secondaryContainer = Color(0xFF1C3454),
    onSecondaryContainer = Color(0xFFCFE2FF),
    tertiary = Color(0xFFF0B45A),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFE7EBF2),
    surface = Color(0xFF121722),
    onSurface = Color(0xFFE7EBF2),
    surfaceVariant = Color(0xFF1B2230),
    onSurfaceVariant = Color(0xFF9DAABC),
    outline = Color(0xFF2C3646),
    outlineVariant = Color(0xFF232C3A),
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF3A0A0A),
    errorContainer = Color(0xFF5A1A1A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFFB45309),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEDF0F4),
    onSurfaceVariant = Color(0xFF5A6678),
    outline = Color(0xFFD5DBE3),
    outlineVariant = Color(0xFFE4E8EE),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E4),
    onErrorContainer = Color(0xFF7F1D1D),
)

@Composable
fun FreeAIKeysTheme(
    themeMode: String,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content,
    )
}

/** Parses "#RRGGBB" / "#AARRGGBB" into a Compose Color, falling back to [fallback]. */
fun parseHexColor(hex: String, fallback: Color): Color {
    val h = hex.trim().removePrefix("#")
    return runCatching {
        when (h.length) {
            6 -> Color(0xFF000000 or h.toLong(16))
            8 -> Color(h.toLong(16))
            else -> fallback
        }
    }.getOrDefault(fallback)
}
