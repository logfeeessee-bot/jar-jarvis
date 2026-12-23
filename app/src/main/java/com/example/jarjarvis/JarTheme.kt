package com.example.jarvis

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Selectable HUD accent themes. The app is dark-HUD only; only the neon accent changes.
 */
enum class JarThemeColor(
    val label: String,
    val accent: Color,
    val accentDim: Color,
    val accentSecondary: Color,
) {
    CYAN("Cyan", Color(0xFF00E5FF), Color(0xFF00727F), Color(0xFFFFB300)),
    AMBER("Amber", Color(0xFFFFB300), Color(0xFF7F5900), Color(0xFF00E5FF)),
    GREEN("Green", Color(0xFF00FF88), Color(0xFF007A44), Color(0xFFFFB300)),
    RED("Red", Color(0xFFFF3B4E), Color(0xFF7F1D27), Color(0xFFFFB300)),
    VIOLET("Violet", Color(0xFFB388FF), Color(0xFF523A85), Color(0xFFFFB300)),
    WHITE("White", Color(0xFFF2F7F9), Color(0xFF7C878B), Color(0xFFFFB300));

    companion object {
        fun fromName(name: String?): JarThemeColor =
            values().firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: CYAN
    }
}

/**
 * Full HUD palette derived from one accent theme.
 */
@Immutable
data class JarColors(
    val background: Color,
    val backgroundDeep: Color,
    val panel: Color,
    val panelStrong: Color,
    val panelBorder: Color,
    val accent: Color,
    val accentDim: Color,
    val accentSecondary: Color,
    val glow: Color,
    val gridLine: Color,
    val scanLine: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDim: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
    val iconTint: Color,
)

fun jarColorsFor(theme: JarThemeColor): JarColors = JarColors(
    background = Color(0xFF030608),
    backgroundDeep = Color(0xFF010203),
    panel = Color(0xCC071016),
    panelStrong = Color(0xE6081218),
    panelBorder = theme.accent.copy(alpha = 0.32f),
    accent = theme.accent,
    accentDim = theme.accentDim,
    accentSecondary = theme.accentSecondary,
    glow = theme.accent.copy(alpha = 0.45f),
    gridLine = theme.accent.copy(alpha = 0.06f),
    scanLine = theme.accent.copy(alpha = 0.045f),
    textPrimary = Color(0xFFE8F7FA),
    textSecondary = Color(0xFF9FC0C8),
    textDim = Color(0xFF5E7B84),
    ok = Color(0xFF00E676),
    warn = Color(0xFFFFB300),
    danger = Color(0xFFFF3B4E),
    iconTint = Color.White,
)

val LocalJarColors = staticCompositionLocalOf { jarColorsFor(JarThemeColor.CYAN) }

private val HudFont = FontFamily.Monospace

private fun hudStyle(
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    spacing: Double = 0.6,
    lineHeight: Int = size + 7,
) = TextStyle(
    fontFamily = HudFont,
    fontWeight = weight,
    fontSize = size.sp,
    letterSpacing = spacing.sp,
    lineHeight = lineHeight.sp,
)

val JarTypography = Typography(
    displayLarge = hudStyle(36, FontWeight.Bold, 2.4, 44),
    displayMedium = hudStyle(30, FontWeight.Bold, 2.0, 38),
    displaySmall = hudStyle(26, FontWeight.Bold, 1.6, 34),
    headlineLarge = hudStyle(24, FontWeight.Bold, 1.4, 32),
    headlineMedium = hudStyle(21, FontWeight.Bold, 1.2, 28),
    headlineSmall = hudStyle(19, FontWeight.SemiBold, 1.0, 26),
    titleLarge = hudStyle(18, FontWeight.SemiBold, 1.0, 24),
    titleMedium = hudStyle(16, FontWeight.SemiBold, 0.8, 22),
    titleSmall = hudStyle(14, FontWeight.SemiBold, 0.8, 20),
    bodyLarge = hudStyle(16, FontWeight.Normal, 0.4, 24),
    bodyMedium = hudStyle(14, FontWeight.Normal, 0.4, 21),
    bodySmall = hudStyle(12, FontWeight.Normal, 0.4, 18),
    labelLarge = hudStyle(14, FontWeight.SemiBold, 1.2, 18),
    labelMedium = hudStyle(12, FontWeight.SemiBold, 1.0, 16),
    labelSmall = hudStyle(10, FontWeight.SemiBold, 1.0, 14),
)

/**
 * HUD theme entry point. Dark only; accent comes from [themeColor].
 */
@Composable
fun JarTheme(
    themeColor: JarThemeColor = JarThemeColor.CYAN,
    content: @Composable () -> Unit,
) {
    val jarColors = jarColorsFor(themeColor)
    val colorScheme = darkColorScheme(
        primary = jarColors.accent,
        onPrimary = Color(0xFF00141A),
        primaryContainer = jarColors.accentDim,
        onPrimaryContainer = jarColors.textPrimary,
        secondary = jarColors.accentSecondary,
        onSecondary = Color(0xFF1A1200),
        secondaryContainer = Color(0xFF2A1F00),
        onSecondaryContainer = jarColors.textPrimary,
        tertiary = jarColors.accent,
        onTertiary = Color(0xFF00141A),
        background = jarColors.background,
        onBackground = jarColors.textPrimary,
        surface = jarColors.background,
        onSurface = jarColors.textPrimary,
        surfaceVariant = jarColors.panel,
        onSurfaceVariant = jarColors.textSecondary,
        surfaceContainer = jarColors.panel,
        surfaceContainerHigh = jarColors.panelStrong,
        surfaceContainerHighest = jarColors.panelStrong,
        outline = jarColors.panelBorder,
        outlineVariant = jarColors.gridLine,
        error = jarColors.danger,
        onError = Color.Black,
        errorContainer = Color(0xFF3A0D12),
        onErrorContainer = Color(0xFFFFD9DD),
        scrim = Color(0xCC000000),
        inverseSurface = jarColors.textPrimary,
        inverseOnSurface = jarColors.background,
        inversePrimary = jarColors.accentDim,
    )

    CompositionLocalProvider(LocalJarColors provides jarColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JarTypography,
            content = content,
        )
    }
}

/**
 * Access to the active HUD palette from any composable: `JarTheme.colors.accent`.
 */
object JarTheme {
    val colors: JarColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJarColors.current
}
