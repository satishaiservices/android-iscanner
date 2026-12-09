package `in`.satishyadav.iscanner.domain.time

import `in`.satishyadav.iscanner.domain.model.ResolvedTheme
import `in`.satishyadav.iscanner.domain.model.ThemePreferences
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Pure schedule evaluator for the 06:00 Day / 18:00 Night auto-scheduler.
 */
class DayNightScheduleEvaluator {

    fun isDarkAt(localTime: LocalTime): Boolean =
        localTime < DAY_START_TIME || localTime >= NIGHT_START_TIME

    fun resolve(preferences: ThemePreferences, now: ZonedDateTime): ResolvedTheme {
        val isDark = when (preferences.mode) {
            ThemeScheduleMode.AUTO -> isDarkAt(now.toLocalTime())
            ThemeScheduleMode.DAY -> false
            ThemeScheduleMode.NIGHT -> true
        }
        val nextTransitionLabel = when (preferences.mode) {
            ThemeScheduleMode.AUTO -> if (isDark) "06:00" else "18:00"
            ThemeScheduleMode.DAY -> "Pinned Day"
            ThemeScheduleMode.NIGHT -> "Pinned Night"
        }
        return ResolvedTheme(
            family = preferences.family,
            mode = preferences.mode,
            isDark = isDark,
            variantName = preferences.family.variantName(isDark),
            nextTransitionLabel = nextTransitionLabel
        )
    }

    fun millisUntilNextBoundary(now: ZonedDateTime): Long {
        val localTime = now.toLocalTime()
        val nextBoundary = when {
            localTime < DAY_START_TIME -> now.toLocalDate().atTime(DAY_START_TIME).atZone(now.zone)
            localTime < NIGHT_START_TIME -> now.toLocalDate().atTime(NIGHT_START_TIME).atZone(now.zone)
            else -> now.toLocalDate().plusDays(1).atTime(DAY_START_TIME).atZone(now.zone)
        }
        return Duration.between(now, nextBoundary).toMillis().coerceAtLeast(MIN_BOUNDARY_DELAY_MS)
    }

    companion object {
        val DAY_START_TIME: LocalTime = LocalTime.of(6, 0)
        val NIGHT_START_TIME: LocalTime = LocalTime.of(18, 0)
        private const val MIN_BOUNDARY_DELAY_MS = 1_000L
    }
}
