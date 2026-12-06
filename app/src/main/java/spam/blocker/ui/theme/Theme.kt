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
import spam.blocker.R
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Dwarpal: Inter (SIL OFL 1.1, see Docs/Inter-OFL.txt) as the app-wide font.
private fun inter(w: Int) = Font(
    R.font.inter,
    weight = FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)
val InterFamily = FontFamily(inter(400), inter(500), inter(600), inter(700))

private fun TextStyle.inter(spacing: Float = 0f) =
    copy(fontFamily = InterFamily, letterSpacing = spacing.sp)

private val AppTypography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.inter(), displayMedium = t.displayMedium.inter(), displaySmall = t.displaySmall.inter(),
        headlineLarge = t.headlineLarge.inter(), headlineMedium = t.headlineMedium.inter(), headlineSmall = t.headlineSmall.inter(),
        titleLarge = t.titleLarge.inter(), titleMedium = t.titleMedium.inter(), titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.inter(0.1f), bodyMedium = t.bodyMedium.inter(0.1f), bodySmall = t.bodySmall.inter(0.2f),
        labelLarge = t.labelLarge.inter(0.1f), labelMedium = t.labelMedium.inter(0.2f), labelSmall = t.labelSmall.inter(0.2f),
    )
}

// Dwarpal: theme mode, 0 = auto (system), 1 = light, 2 = dark. -1 = not loaded yet.
val ThemeMode = mutableStateOf(-1)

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
    if (ThemeMode.value < 0) ThemeMode.value = spam.blocker.util.spf.Global(ctx).themeMode
    val systemDark = isSystemInDarkTheme()
    val dark = when (ThemeMode.value) {
        1 -> false
        2 -> true
        else -> systemDark
    }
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
        typography = AppTypography,
        content = content,
    )
}
