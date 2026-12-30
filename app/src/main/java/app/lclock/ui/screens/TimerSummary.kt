package app.lclock.ui.screens

import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import app.lclock.core.clockFormat
import app.lclock.core.nextExpiring
import java.time.Duration

/**
 * Display model for the top summary on the Timers screen.
 */
data class TimerSummaryState(
    val lead: String,
    val big: String,
    val isFinished: Boolean = false,
    val isRunning: Boolean = false,
)

/**
 * Orders timers for display: finished timers first, then running timers by earliest
 * remaining time, then paused/idle timers by remaining time, with [ClockTimer.id] as tiebreaker.
 */
fun orderTimers(
    timers: List<ClockTimer>,
    nowElapsedMillis: Long,
): List<ClockTimer> = timers.sortedWith(
    compareBy<ClockTimer>(
        { timerSortGroup(it.state) },
        { it.remaining(nowElapsedMillis).toMillis() },
        { it.id },
    ),
)

private fun timerSortGroup(state: TimerState): Int = when (state) {
    TimerState.FINISHED -> 0
    TimerState.RUNNING -> 1
    TimerState.PAUSED -> 2
    TimerState.IDLE -> 3
}

/**
 * Computes the summary lead label and primary headline for [timers] at [nowElapsedMillis].
 *
 * - Finished timer present: `"<Name>"` / `"Time is up"` (or `"<N> timers"` when multiple).
 * - Running timer present: `"<Name> finishes in"` / formatted remaining time of the first to end.
 * - Otherwise: `"Nothing running"` / `"Paused"`.
 */
fun summarizeTimers(
    timers: List<ClockTimer>,
    nowElapsedMillis: Long,
): TimerSummaryState {
    val finished = timers.filter { it.state == TimerState.FINISHED }
    if (finished.isNotEmpty()) {
        val lead = if (finished.size == 1) {
            finished.first().label.ifBlank { "Timer" }
        } else {
            "${finished.size} timers"
        }
        return TimerSummaryState(
            lead = lead,
            big = "Time is up",
            isFinished = true,
            isRunning = false,
        )
    }

    val next = timers.nextExpiring(nowElapsedMillis)
    if (next != null) {
        val remaining = next.remaining(nowElapsedMillis)
        val name = next.label.ifBlank { "Timer" }
        return TimerSummaryState(
            lead = "$name finishes in",
            big = remaining.clockFormat(withHours = remaining.toHours() > 0),
            isFinished = false,
            isRunning = true,
        )
    }

    return TimerSummaryState(
        lead = "Nothing running",
        big = "Paused",
        isFinished = false,
        isRunning = false,
    )
}

/**
 * Splits a draft [Duration] into zero-padded `(hours, minutes, seconds)` strings.
 */
fun formatDraftParts(duration: Duration): Triple<String, String, String> {
    val total = duration.seconds.coerceAtLeast(0L)
    val h = (total / 3600).coerceAtMost(99L)
    val m = (total % 3600) / 60
    val s = total % 60
    return Triple("%02d".format(h), "%02d".format(m), "%02d".format(s))
}
