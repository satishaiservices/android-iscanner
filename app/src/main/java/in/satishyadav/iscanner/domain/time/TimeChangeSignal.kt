package `in`.satishyadav.iscanner.domain.time

import kotlinx.coroutines.flow.Flow

/**
 * Emits a signal whenever wall-clock time, timezone, date, or a 06:00/18:00 boundary changes.
 */
interface TimeChangeSignal {
    fun observeTimeTransitions(): Flow<Unit>
}
