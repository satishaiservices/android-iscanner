package `in`.satishyadav.iscanner

import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.domain.repository.ThemePreferencesRepository
import `in`.satishyadav.iscanner.domain.time.DayNightScheduleEvaluator
import `in`.satishyadav.iscanner.domain.time.TimeChangeSignal
import `in`.satishyadav.iscanner.domain.usecase.ObserveResolvedThemeUseCase
import `in`.satishyadav.iscanner.ui.theme.ThemePaletteRegistry
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSchedulerAndPaletteTest {

    private val evaluator = DayNightScheduleEvaluator()
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `exact 05_59, 06_00, 17_59, and 18_00 boundary transitions switch Day and Night accurately`() {
        assertTrue("05:59 must be Night", evaluator.isDarkAt(LocalTime.of(5, 59)))
        assertFalse("06:00 must be Day", evaluator.isDarkAt(LocalTime.of(6, 0)))
        assertFalse("17:59 must be Day", evaluator.isDarkAt(LocalTime.of(17, 59)))
        assertTrue("18:00 must be Night", evaluator.isDarkAt(LocalTime.of(18, 0)))

        val at0559 = evaluator.resolve(ThemePreferences(), ZonedDateTime.of(2026, 12, 9, 5, 59, 0, 0, zone))
        assertTrue(at0559.isDark)
        assertEquals("Espresso", at0559.variantName)

        val at0600 = evaluator.resolve(ThemePreferences(), ZonedDateTime.of(2026, 12, 9, 6, 0, 0, 0, zone))
        assertFalse(at0600.isDark)
        assertEquals("Latte", at0600.variantName)

        val at1759 = evaluator.resolve(ThemePreferences(), ZonedDateTime.of(2026, 12, 9, 17, 59, 0, 0, zone))
        assertFalse(at1759.isDark)
        assertEquals("Latte", at1759.variantName)

        val at1800 = evaluator.resolve(ThemePreferences(), ZonedDateTime.of(2026, 12, 9, 18, 0, 0, 0, zone))
        assertTrue(at1800.isDark)
        assertEquals("Espresso", at1800.variantName)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `ObserveResolvedThemeUseCase reacts to manual DAY, NIGHT, and AUTO overrides`() = runTest {
        val repo = FakeThemePreferencesRepository()
        val timeSignal = FakeTimeChangeSignal()
        var currentClock = ZonedDateTime.of(2026, 12, 9, 12, 0, 0, 0, zone) // Noon (Day)

        val useCase = ObserveResolvedThemeUseCase(
            repository = repo,
            timeChangeSignal = timeSignal,
            scheduleEvaluator = evaluator,
            clockProvider = { currentClock }
        )

        val emissions = mutableListOf<Boolean>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            useCase().take(4).toList().forEach { emissions.add(it.isDark) }
        }

        // Initial tick at noon AUTO -> Day (false)
        timeSignal.emitTick()
        // Override to NIGHT -> true
        repo.setScheduleMode(ThemeScheduleMode.NIGHT)
        // Override to DAY -> false
        repo.setScheduleMode(ThemeScheduleMode.DAY)
        // Return to AUTO and move clock to 18:00 -> Night (true)
        currentClock = ZonedDateTime.of(2026, 12, 9, 18, 0, 0, 0, zone)
        repo.setScheduleMode(ThemeScheduleMode.AUTO)
        timeSignal.emitTick()

        job.join()
        assertEquals(listOf(false, true, false, true), emissions)

        val finalTheme = useCase().first()
        assertEquals(ThemeFamily.COFFEE, finalTheme.family)
        assertTrue(finalTheme.isDark)
    }

    @Test
    fun `all 5 theme families and 10 paired day night hex color tokens match specification`() {
        // 1. Coffee
        ThemePaletteRegistry.get(ThemeFamily.COFFEE, false).apply {
            assertEquals("Latte", variantName)
            assertEquals(0xFFFAF4EE, backgroundHex)
            assertEquals(0xFFEFE4D8, surfaceHex)
            assertEquals(0xFF5C341E, primaryHex)
            assertEquals(0xFF23150D, onSurfaceHex)
            assertEquals(0xFFE5D5C4, surfaceVariantHex)
            assertEquals(0xFFCBB6A2, outlineHex)
        }
        ThemePaletteRegistry.get(ThemeFamily.COFFEE, true).apply {
            assertEquals("Espresso", variantName)
            assertEquals(0xFF18110D, backgroundHex)
            assertEquals(0xFF261B14, surfaceHex)
            assertEquals(0xFFDFB48C, primaryHex)
            assertEquals(0xFFF4ECE4, onSurfaceHex)
            assertEquals(0xFF34261D, surfaceVariantHex)
            assertEquals(0xFF523E30, outlineHex)
        }

        // 2. Aquatic Blue
        ThemePaletteRegistry.get(ThemeFamily.AQUATIC_BLUE, false).apply {
            assertEquals("Mist", variantName)
            assertEquals(0xFFF2F5F8, backgroundHex)
            assertEquals(0xFFE1E8EF, surfaceHex)
            assertEquals(0xFF0277BD, primaryHex)
            assertEquals(0xFF102027, onSurfaceHex)
            assertEquals(0xFFD2DCE6, surfaceVariantHex)
            assertEquals(0xFFB0C1D0, outlineHex)
        }
        ThemePaletteRegistry.get(ThemeFamily.AQUATIC_BLUE, true).apply {
            assertEquals("Abyss", variantName)
            assertEquals(0xFF0E151B, backgroundHex)
            assertEquals(0xFF18242E, surfaceHex)
            assertEquals(0xFF4FC3F7, primaryHex)
            assertEquals(0xFFE8F1F5, onSurfaceHex)
            assertEquals(0xFF223341, surfaceVariantHex)
            assertEquals(0xFF33495B, outlineHex)
        }

        // 3. Lavender
        ThemePaletteRegistry.get(ThemeFamily.LAVENDER, false).apply {
            assertEquals("Lilac", variantName)
            assertEquals(0xFFF6F3FA, backgroundHex)
            assertEquals(0xFFEAE2F5, surfaceHex)
            assertEquals(0xFF6A1B9A, primaryHex)
            assertEquals(0xFF1E102B, onSurfaceHex)
            assertEquals(0xFFDFD3EE, surfaceVariantHex)
            assertEquals(0xFFC2B2D8, outlineHex)
        }
        ThemePaletteRegistry.get(ThemeFamily.LAVENDER, true).apply {
            assertEquals("Velvet", variantName)
            assertEquals(0xFF16121E, backgroundHex)
            assertEquals(0xFF231C30, surfaceHex)
            assertEquals(0xFFCE93D8, primaryHex)
            assertEquals(0xFFF2ECF8, onSurfaceHex)
            assertEquals(0xFF302642, surfaceVariantHex)
            assertEquals(0xFF4A3B62, outlineHex)
        }

        // 4. Emerald Sage
        ThemePaletteRegistry.get(ThemeFamily.EMERALD_SAGE, false).apply {
            assertEquals("Mint", variantName)
            assertEquals(0xFFF1F6F3, backgroundHex)
            assertEquals(0xFFE0ECE5, surfaceHex)
            assertEquals(0xFF1B5E20, primaryHex)
            assertEquals(0xFF0E2412, onSurfaceHex)
            assertEquals(0xFFD0E1D7, surfaceVariantHex)
            assertEquals(0xFFAEC6B7, outlineHex)
        }
        ThemePaletteRegistry.get(ThemeFamily.EMERALD_SAGE, true).apply {
            assertEquals("Forest", variantName)
            assertEquals(0xFF0F1713, backgroundHex)
            assertEquals(0xFF192720, surfaceHex)
            assertEquals(0xFF81C784, primaryHex)
            assertEquals(0xFFE6F2EA, onSurfaceHex)
            assertEquals(0xFF23362C, surfaceVariantHex)
            assertEquals(0xFF354F41, outlineHex)
        }

        // 5. Crimson Slate
        ThemePaletteRegistry.get(ThemeFamily.CRIMSON_SLATE, false).apply {
            assertEquals("Alabaster", variantName)
            assertEquals(0xFFF7F3F3, backgroundHex)
            assertEquals(0xFFECE2E3, surfaceHex)
            assertEquals(0xFF9A1B2E, primaryHex)
            assertEquals(0xFF261013, onSurfaceHex)
            assertEquals(0xFFE0D2D4, surfaceVariantHex)
            assertEquals(0xFFC9B2B6, outlineHex)
        }
        ThemePaletteRegistry.get(ThemeFamily.CRIMSON_SLATE, true).apply {
            assertEquals("Obsidian", variantName)
            assertEquals(0xFF171112, backgroundHex)
            assertEquals(0xFF261C1D, surfaceHex)
            assertEquals(0xFFEF9A9A, primaryHex)
            assertEquals(0xFFF5EBEB, onSurfaceHex)
            assertEquals(0xFF352729, surfaceVariantHex)
            assertEquals(0xFF533C3F, outlineHex)
        }
    }

    private class FakeThemePreferencesRepository : ThemePreferencesRepository {
        private val state = MutableStateFlow(ThemePreferences())
        override val preferences: Flow<ThemePreferences> = state
        override suspend fun setThemeFamily(family: ThemeFamily) {
            state.value = state.value.copy(family = family)
        }
        override suspend fun setScheduleMode(mode: ThemeScheduleMode) {
            state.value = state.value.copy(mode = mode)
        }
    }

    private class FakeTimeChangeSignal : TimeChangeSignal {
        private val ticks = MutableSharedFlow<Unit>(replay = 1)
        override fun observeTimeTransitions(): Flow<Unit> = ticks
        suspend fun emitTick() = ticks.emit(Unit)
    }
}
