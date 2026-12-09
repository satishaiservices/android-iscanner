package `in`.satishyadav.iscanner.data.time

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import `in`.satishyadav.iscanner.domain.time.DayNightScheduleEvaluator
import `in`.satishyadav.iscanner.domain.time.TimeChangeSignal
import java.time.ZonedDateTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Observes both dynamic OS time/timezone/date broadcasts and exact 06:00 / 18:00 wall-clock boundaries.
 */
class SystemTimeChangeObserver(
    private val appContext: Context,
    private val scheduleEvaluator: DayNightScheduleEvaluator
) : TimeChangeSignal {

    override fun observeTimeTransitions(): Flow<Unit> = callbackFlow {
        var boundaryJob: Job? = null

        fun rescheduleBoundaryTimer() {
            boundaryJob?.cancel()
            boundaryJob = launch {
                while (isActive) {
                    val waitMillis = scheduleEvaluator.millisUntilNextBoundary(ZonedDateTime.now())
                    delay(waitMillis)
                    trySend(Unit)
                }
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action in WATCHED_ACTIONS) {
                    trySend(Unit)
                    rescheduleBoundaryTimer()
                }
            }
        }

        val filter = IntentFilter().apply {
            WATCHED_ACTIONS.forEach(::addAction)
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // Emit initial tick and arm the next 06:00 / 18:00 boundary timer.
        trySend(Unit)
        rescheduleBoundaryTimer()

        awaitClose {
            boundaryJob?.cancel()
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    private companion object {
        val WATCHED_ACTIONS = setOf(
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED
        )
    }
}
