package spam.blocker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import spam.blocker.G

// Dwarpal: colour of the filled "card" sections, follows the dynamic scheme.
val CardColor = mutableStateOf(Color(0xff2a2a2e))

// Dwarpal fallback scheme for Android < 12 (no wallpaper colours): saffron accent.
private val FallbackDark = darkColorScheme(
    primary = Color(0xFFFFB870),
    secondary = Color(0xFFE2C0A4),
    tertiary = Color(0xFFBFCC9A),
    surface = Color(0xFF1A1512),
    surfaceContainer = Color(0xFF27211D),
    onSurfaceVariant = Color(0xFFD6C3B6),
    outline = Color(0xFF9F8D82),
    error = Color(0xFFFFB4AB),
)
private val FallbackLight = lightColorScheme(
    primary = Color(0xFF8B5000),
    secondary = Color(0xFF725A44),
    tertiary = Color(0xFF566339),
    surface = Color(0xFFFFF8F5),
    surfaceContainer = Color(0xFFF7ECE5),
    onSurfaceVariant = Color(0xFF52443B),
    outline = Color(0xFF84746A),
    error = Color(0xFFBA1A1A),
)

// Push the Material You scheme into the app's own palette (in memory only, not saved),
// so every existing screen that reads G.palette picks up the wallpaper colours.
private fun applySchemeToPalette(s: ColorScheme, dark: Boolean) {
    val p = G.palette
    fun set(key: String, c: Color) {
        p.allColors.firstOrNull { it.key == key }?.state?.let { if (it.value != c) it.value = c }
    }
    set("background", s.surface)
    set("text", s.onSurfaceVariant)
    set("info", s.primary)
    set("enabled", s.primary)
    set("disabled", s.outline)
    set("priority", s.tertiary)
    set("regexFlags", s.secondary)
    set("error", s.error)
    set("success", if (dark) Color(0xFF7DDB8F) else Color(0xFF1E7A35))
    set("warning", if (dark) Color(0xFFFFB86B) else Color(0xFFB35A00))
    if (CardColor.value != s.surfaceContainer) CardColor.value = s.surfaceContainer
}

@Composable
fun AppTheme(
    content: @Composable () -> Unit
) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        if (dark) FallbackDark else FallbackLight
    }

    // Apply synchronously before first draw, and again whenever the scheme changes.
    applySchemeToPalette(scheme, dark)
    SideEffect { applySchemeToPalette(scheme, dark) }

    MaterialTheme(
        colorScheme = scheme.copy(
            background = scheme.surface,
            surfaceContainer = scheme.surfaceContainer,
        ),
        content = content,
    )
}
