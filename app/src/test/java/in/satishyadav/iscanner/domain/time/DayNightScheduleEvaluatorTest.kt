package `in`.satishyadav.iscanner.domain.time

import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayNightScheduleEvaluatorTest {

    private val evaluator = DayNightScheduleEvaluator()
    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `isDarkAt switches to Day at 06_00 and Night at 18_00`() {
        assertTrue(evaluator.isDarkAt(LocalTime.of(0, 0)))
        assertTrue(evaluator.isDarkAt(LocalTime.of(5, 59)))
        assertFalse(evaluator.isDarkAt(LocalTime.of(6, 0)))
        assertFalse(evaluator.isDarkAt(LocalTime.of(12, 30)))
        assertFalse(evaluator.isDarkAt(LocalTime.of(17, 59)))
        assertTrue(evaluator.isDarkAt(LocalTime.of(18, 0)))
        assertTrue(evaluator.isDarkAt(LocalTime.of(23, 59)))
    }

    @Test
    fun `resolve respects forced DAY and NIGHT modes regardless of clock`() {
        val midnight = ZonedDateTime.of(2026, 12, 9, 1, 0, 0, 0, zone)
        val noon = ZonedDateTime.of(2026, 12, 9, 13, 0, 0, 0, zone)

        val forcedDay = evaluator.resolve(
            ThemePreferences(family = ThemeFamily.COFFEE, mode = ThemeScheduleMode.DAY),
            midnight
        )
        assertFalse(forcedDay.isDark)
        assertEquals("Latte", forcedDay.variantName)

        val forcedNight = evaluator.resolve(
            ThemePreferences(family = ThemeFamily.COFFEE, mode = ThemeScheduleMode.NIGHT),
            noon
        )
        assertTrue(forcedNight.isDark)
        assertEquals("Espresso", forcedNight.variantName)
    }

    @Test
    fun `millisUntilNextBoundary computes exact durations to 06_00 and 18_00`() {
        val beforeMorning = ZonedDateTime.of(2026, 12, 9, 5, 30, 0, 0, zone)
        assertEquals(30 * 60 * 1_000L, evaluator.millisUntilNextBoundary(beforeMorning))

        val afternoon = ZonedDateTime.of(2026, 12, 9, 17, 0, 0, 0, zone)
        assertEquals(60 * 60 * 1_000L, evaluator.millisUntilNextBoundary(afternoon))

        val lateNight = ZonedDateTime.of(2026, 12, 9, 23, 0, 0, 0, zone)
        assertEquals(7 * 60 * 60 * 1_000L, evaluator.millisUntilNextBoundary(lateNight))
    }
}
