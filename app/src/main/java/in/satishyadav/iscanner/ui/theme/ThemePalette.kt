package `in`.satishyadav.iscanner.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import `in`.satishyadav.iscanner.domain.model.ThemeFamily

/**
 * Exact ARGB palette tokens for a Day or Night variant of a ThemeFamily.
 */
data class ThemePalette(
    val family: ThemeFamily,
    val variantName: String,
    val isDark: Boolean,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val primaryHex: Long,
    val onSurfaceHex: Long,
    val surfaceVariantHex: Long,
    val outlineHex: Long
) {
    val background: Color get() = Color(backgroundHex)
    val surface: Color get() = Color(surfaceHex)
    val primary: Color get() = Color(primaryHex)
    val onSurface: Color get() = Color(onSurfaceHex)
    val surfaceVariant: Color get() = Color(surfaceVariantHex)
    val outline: Color get() = Color(outlineHex)

    fun toColorScheme(): ColorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = background,
            primaryContainer = surfaceVariant,
            onPrimaryContainer = primary,
            secondary = primary,
            onSecondary = background,
            secondaryContainer = surfaceVariant,
            onSecondaryContainer = onSurface,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurface.copy(alpha = 0.78f),
            surfaceContainerLowest = background,
            surfaceContainerLow = background,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceVariant,
            surfaceContainerHighest = surfaceVariant,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = surfaceVariant,
            onPrimaryContainer = primary,
            secondary = primary,
            onSecondary = Color.White,
            secondaryContainer = surfaceVariant,
            onSecondaryContainer = onSurface,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurface.copy(alpha = 0.78f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = background,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceVariant,
            surfaceContainerHighest = surfaceVariant,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f)
        )
    }
}

object ThemePaletteRegistry {

    val coffeeDay = ThemePalette(
        family = ThemeFamily.COFFEE,
        variantName = "Latte",
        isDark = false,
        backgroundHex = 0xFFFAF4EE,
        surfaceHex = 0xFFEFE4D8,
        primaryHex = 0xFF5C341E,
        onSurfaceHex = 0xFF23150D,
        surfaceVariantHex = 0xFFE5D5C4,
        outlineHex = 0xFFCBB6A2
    )

    val coffeeNight = ThemePalette(
        family = ThemeFamily.COFFEE,
        variantName = "Espresso",
        isDark = true,
        backgroundHex = 0xFF18110D,
        surfaceHex = 0xFF261B14,
        primaryHex = 0xFFDFB48C,
        onSurfaceHex = 0xFFF4ECE4,
        surfaceVariantHex = 0xFF34261D,
        outlineHex = 0xFF523E30
    )

    val aquaticBlueDay = ThemePalette(
        family = ThemeFamily.AQUATIC_BLUE,
        variantName = "Mist",
        isDark = false,
        backgroundHex = 0xFFF2F5F8,
        surfaceHex = 0xFFE1E8EF,
        primaryHex = 0xFF0277BD,
        onSurfaceHex = 0xFF102027,
        surfaceVariantHex = 0xFFD2DCE6,
        outlineHex = 0xFFB0C1D0
    )

    val aquaticBlueNight = ThemePalette(
        family = ThemeFamily.AQUATIC_BLUE,
        variantName = "Abyss",
        isDark = true,
        backgroundHex = 0xFF0E151B,
        surfaceHex = 0xFF18242E,
        primaryHex = 0xFF4FC3F7,
        onSurfaceHex = 0xFFE8F1F5,
        surfaceVariantHex = 0xFF223341,
        outlineHex = 0xFF33495B
    )

    val lavenderDay = ThemePalette(
        family = ThemeFamily.LAVENDER,
        variantName = "Lilac",
        isDark = false,
        backgroundHex = 0xFFF6F3FA,
        surfaceHex = 0xFFEAE2F5,
        primaryHex = 0xFF6A1B9A,
        onSurfaceHex = 0xFF1E102B,
        surfaceVariantHex = 0xFFDFD3EE,
        outlineHex = 0xFFC2B2D8
    )

    val lavenderNight = ThemePalette(
        family = ThemeFamily.LAVENDER,
        variantName = "Velvet",
        isDark = true,
        backgroundHex = 0xFF16121E,
        surfaceHex = 0xFF231C30,
        primaryHex = 0xFFCE93D8,
        onSurfaceHex = 0xFFF2ECF8,
        surfaceVariantHex = 0xFF302642,
        outlineHex = 0xFF4A3B62
    )

    val emeraldSageDay = ThemePalette(
        family = ThemeFamily.EMERALD_SAGE,
        variantName = "Mint",
        isDark = false,
        backgroundHex = 0xFFF1F6F3,
        surfaceHex = 0xFFE0ECE5,
        primaryHex = 0xFF1B5E20,
        onSurfaceHex = 0xFF0E2412,
        surfaceVariantHex = 0xFFD0E1D7,
        outlineHex = 0xFFAEC6B7
    )

    val emeraldSageNight = ThemePalette(
        family = ThemeFamily.EMERALD_SAGE,
        variantName = "Forest",
        isDark = true,
        backgroundHex = 0xFF0F1713,
        surfaceHex = 0xFF192720,
        primaryHex = 0xFF81C784,
        onSurfaceHex = 0xFFE6F2EA,
        surfaceVariantHex = 0xFF23362C,
        outlineHex = 0xFF354F41
    )

    val crimsonSlateDay = ThemePalette(
        family = ThemeFamily.CRIMSON_SLATE,
        variantName = "Alabaster",
        isDark = false,
        backgroundHex = 0xFFF7F3F3,
        surfaceHex = 0xFFECE2E3,
        primaryHex = 0xFF9A1B2E,
        onSurfaceHex = 0xFF261013,
        surfaceVariantHex = 0xFFE0D2D4,
        outlineHex = 0xFFC9B2B6
    )

    val crimsonSlateNight = ThemePalette(
        family = ThemeFamily.CRIMSON_SLATE,
        variantName = "Obsidian",
        isDark = true,
        backgroundHex = 0xFF171112,
        surfaceHex = 0xFF261C1D,
        primaryHex = 0xFFEF9A9A,
        onSurfaceHex = 0xFFF5EBEB,
        surfaceVariantHex = 0xFF352729,
        outlineHex = 0xFF533C3F
    )

    fun get(family: ThemeFamily, isDark: Boolean): ThemePalette = when (family) {
        ThemeFamily.COFFEE -> if (isDark) coffeeNight else coffeeDay
        ThemeFamily.AQUATIC_BLUE -> if (isDark) aquaticBlueNight else aquaticBlueDay
        ThemeFamily.LAVENDER -> if (isDark) lavenderNight else lavenderDay
        ThemeFamily.EMERALD_SAGE -> if (isDark) emeraldSageNight else emeraldSageDay
        ThemeFamily.CRIMSON_SLATE -> if (isDark) crimsonSlateNight else crimsonSlateDay
    }
}
