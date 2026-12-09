package `in`.satishyadav.iscanner.ui.theme

import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun `coffee day and night palettes match exact specification`() {
        val day = ThemePaletteRegistry.get(ThemeFamily.COFFEE, isDark = false)
        assertEquals("Latte", day.variantName)
        assertEquals(0xFFFAF4EE, day.backgroundHex)
        assertEquals(0xFFEFE4D8, day.surfaceHex)
        assertEquals(0xFF5C341E, day.primaryHex)
        assertEquals(0xFF23150D, day.onSurfaceHex)
        assertEquals(0xFFE5D5C4, day.surfaceVariantHex)
        assertEquals(0xFFCBB6A2, day.outlineHex)

        val night = ThemePaletteRegistry.get(ThemeFamily.COFFEE, isDark = true)
        assertEquals("Espresso", night.variantName)
        assertEquals(0xFF18110D, night.backgroundHex)
        assertEquals(0xFF261B14, night.surfaceHex)
        assertEquals(0xFFDFB48C, night.primaryHex)
        assertEquals(0xFFF4ECE4, night.onSurfaceHex)
        assertEquals(0xFF34261D, night.surfaceVariantHex)
        assertEquals(0xFF523E30, night.outlineHex)
    }

    @Test
    fun `aquatic blue lavender emerald sage and crimson slate palettes match specification`() {
        val mist = ThemePaletteRegistry.get(ThemeFamily.AQUATIC_BLUE, isDark = false)
        assertEquals(0xFFF2F5F8, mist.backgroundHex)
        assertEquals(0xFF0277BD, mist.primaryHex)

        val abyss = ThemePaletteRegistry.get(ThemeFamily.AQUATIC_BLUE, isDark = true)
        assertEquals(0xFF0E151B, abyss.backgroundHex)
        assertEquals(0xFF4FC3F7, abyss.primaryHex)

        val lilac = ThemePaletteRegistry.get(ThemeFamily.LAVENDER, isDark = false)
        assertEquals(0xFFF6F3FA, lilac.backgroundHex)
        assertEquals(0xFF6A1B9A, lilac.primaryHex)

        val velvet = ThemePaletteRegistry.get(ThemeFamily.LAVENDER, isDark = true)
        assertEquals(0xFF16121E, velvet.backgroundHex)
        assertEquals(0xFFCE93D8, velvet.primaryHex)

        val mint = ThemePaletteRegistry.get(ThemeFamily.EMERALD_SAGE, isDark = false)
        assertEquals(0xFFF1F6F3, mint.backgroundHex)
        assertEquals(0xFF1B5E20, mint.primaryHex)

        val forest = ThemePaletteRegistry.get(ThemeFamily.EMERALD_SAGE, isDark = true)
        assertEquals(0xFF0F1713, forest.backgroundHex)
        assertEquals(0xFF81C784, forest.primaryHex)

        val alabaster = ThemePaletteRegistry.get(ThemeFamily.CRIMSON_SLATE, isDark = false)
        assertEquals(0xFFF7F3F3, alabaster.backgroundHex)
        assertEquals(0xFF9A1B2E, alabaster.primaryHex)

        val obsidian = ThemePaletteRegistry.get(ThemeFamily.CRIMSON_SLATE, isDark = true)
        assertEquals(0xFF171112, obsidian.backgroundHex)
        assertEquals(0xFFEF9A9A, obsidian.primaryHex)
    }
}
