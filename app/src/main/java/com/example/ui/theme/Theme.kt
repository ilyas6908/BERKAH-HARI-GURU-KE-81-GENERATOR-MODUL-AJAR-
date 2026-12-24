package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class SchoolAccentTheme(
    val key: String,
    val label: String,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
) {
    EMERALD(
        key = "emerald",
        label = "Merdeka Teal",
        lightPrimary = EmeraldPrimary,
        lightContainer = EmeraldContainer,
        lightOnContainer = EmeraldOnContainer,
        darkPrimary = DarkEmeraldPrimary,
        darkContainer = DarkEmeraldContainer,
        darkOnContainer = DarkEmeraldOnContainer
    ),
    NUSANTARA_BLUE(
        key = "blue",
        label = "Biru Nusantara",
        lightPrimary = Color(0xFF1D4ED8),
        lightContainer = Color(0xFFDBEAFE),
        lightOnContainer = Color(0xFF1E3A8A),
        darkPrimary = Color(0xFF93C5FD),
        darkContainer = Color(0xFF1E3A8A),
        darkOnContainer = Color(0xFFDBEAFE)
    ),
    KEMENAG_GREEN(
        key = "kemenag",
        label = "Hijau Madrasah",
        lightPrimary = Color(0xFF166534),
        lightContainer = Color(0xFFDCFCE7),
        lightOnContainer = Color(0xFF14532D),
        darkPrimary = Color(0xFF86EFAC),
        darkContainer = Color(0xFF14532D),
        darkOnContainer = Color(0xFFDCFCE7)
    ),
    INDIGO(
        key = "indigo",
        label = "Indigo Akademik",
        lightPrimary = Color(0xFF4338CA),
        lightContainer = Color(0xFFE0E7FF),
        lightOnContainer = Color(0xFF312E81),
        darkPrimary = Color(0xFFA5B4FC),
        darkContainer = Color(0xFF312E81),
        darkOnContainer = Color(0xFFE0E7FF)
    ),
    AMBER(
        key = "amber",
        label = "Emas Pramuka",
        lightPrimary = Color(0xFF92400E),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF451A03),
        darkPrimary = Color(0xFFFCD34D),
        darkContainer = Color(0xFF78350F),
        darkOnContainer = Color(0xFFFEF3C7)
    ),
    MAROON(
        key = "maroon",
        label = "Maroon Elegan",
        lightPrimary = Color(0xFF881337),
        lightContainer = Color(0xFFFFE4E6),
        lightOnContainer = Color(0xFF4C0519),
        darkPrimary = Color(0xFFFDA4AF),
        darkContainer = Color(0xFF881337),
        darkOnContainer = Color(0xFFFFE4E6)
    );

    companion object {
        fun fromKey(raw: String?): SchoolAccentTheme =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: EMERALD
    }
}

private fun buildDarkScheme(accent: SchoolAccentTheme) = darkColorScheme(
    primary = accent.darkPrimary,
    onPrimary = if (accent == SchoolAccentTheme.EMERALD) DarkEmeraldOnPrimary else Color(0xFF0A1414),
    primaryContainer = accent.darkContainer,
    onPrimaryContainer = accent.darkOnContainer,
    secondary = DarkSaffronSecondary,
    onSecondary = DarkSaffronOnSecondary,
    secondaryContainer = DarkSaffronContainer,
    onSecondaryContainer = DarkSaffronOnContainer,
    tertiary = DarkIndigoTertiary,
    onTertiary = DarkIndigoOnTertiary,
    tertiaryContainer = DarkIndigoContainer,
    onTertiaryContainer = DarkIndigoOnContainer,
    background = DarkBackground,
    onBackground = DarkInkOnSurface,
    surface = DarkSurface,
    onSurface = DarkInkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline
)

private fun buildLightScheme(accent: SchoolAccentTheme) = lightColorScheme(
    primary = accent.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = accent.lightContainer,
    onPrimaryContainer = accent.lightOnContainer,
    secondary = SaffronSecondary,
    onSecondary = SaffronOnSecondary,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = SaffronOnContainer,
    tertiary = IndigoTertiary,
    onTertiary = IndigoOnTertiary,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = IndigoOnContainer,
    background = CreamBackground,
    onBackground = InkOnSurface,
    surface = CreamSurface,
    onSurface = InkOnSurface,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = SubtleOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AjarMerdekaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentTheme: SchoolAccentTheme = SchoolAccentTheme.EMERALD,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) buildDarkScheme(accentTheme) else buildLightScheme(accentTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
