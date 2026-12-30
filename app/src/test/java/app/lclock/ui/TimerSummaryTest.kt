package app.lclock.ui

import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import app.lclock.ui.screens.formatDraftParts
import app.lclock.ui.screens.orderTimers
import app.lclock.ui.screens.summarizeTimers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class TimerSummaryTest {

    @Test
    fun summarizeRunningSelectsFirstToFinish() {
        val now = 10_000L
        val tea = ClockTimer(
            id = 1L,
            label = "Tea",
            total = Duration.ofMinutes(5),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = now + 240_000L,
        )
        val pasta = ClockTimer(
            id = 2L,
            label = "Pasta",
            total = Duration.ofMinutes(9),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = now + 90_000L,
        )
        val paused = ClockTimer(
            id = 3L,
            label = "Paused",
            total = Duration.ofMinutes(1),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofSeconds(10),
        )

        val summary = summarizeTimers(listOf(tea, pasta, paused), now)
        assertEquals("Pasta finishes in", summary.lead)
        assertEquals("1:30", summary.big)
        assertTrue(summary.isRunning)
        assertFalse(summary.isFinished)
    }

    @Test
    fun summarizePausedWhenNoneRunning() {
        val paused = ClockTimer(
            id = 1L,
            label = "Bread",
            total = Duration.ofMinutes(10),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofMinutes(4),
        )

        val summary = summarizeTimers(listOf(paused), 5_000L)
        assertEquals("Nothing running", summary.lead)
        assertEquals("Paused", summary.big)
        assertFalse(summary.isRunning)
        assertFalse(summary.isFinished)
    }

    @Test
    fun summarizeFinishedTakesPriority() {
        val now = 20_000L
        val running = ClockTimer(
            id = 1L,
            label = "Tea",
            total = Duration.ofMinutes(3),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = now + 60_000L,
        )
        val finished = ClockTimer(
            id = 2L,
            label = "Pasta",
            total = Duration.ofMinutes(9),
            state = TimerState.FINISHED,
            pausedRemaining = Duration.ZERO,
        )

        val summary = summarizeTimers(listOf(running, finished), now)
        assertEquals("Pasta", summary.lead)
        assertEquals("Time is up", summary.big)
        assertTrue(summary.isFinished)
        assertFalse(summary.isRunning)
    }

    @Test
    fun summarizeBlankLabelFallsBackToTimer() {
        val now = 1_000L
        val running = ClockTimer(
            id = 1L,
            label = "",
            total = Duration.ofHours(1).plusMinutes(5),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = now + 3_900_000L,
        )

        val summary = summarizeTimers(listOf(running), now)
        assertEquals("Timer finishes in", summary.lead)
        assertEquals("1:05:00", summary.big)
    }

    @Test
    fun orderTimersPlacesFinishedThenRunningByRemainingThenPaused() {
        val now = 50_000L
        val paused = ClockTimer(
            id = 1L,
            label = "Paused",
            total = Duration.ofMinutes(5),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofSeconds(10),
        )
        val runningLater = ClockTimer(
            id = 2L,
            label = "Later",
            total = Duration.ofMinutes(10),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = now + 300_000L,
        )
        val finished = ClockTimer(
            id = 3L,
            label = "Done",
            total = Duration.ofMinutes(2),
            state = TimerState.FINISHED,
            pausedRemaining = Duration.ZERO,
        )
        val runningSoon = ClockTimer(
            id = 4L,
            label = "Soon",
            total = Duration.ofMinutes(3),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = now + 45_000L,
        )

        val ordered = orderTimers(listOf(paused, runningLater, finished, runningSoon), now)
        assertEquals(listOf(3L, 4L, 2L, 1L), ordered.map { it.id })
    }

    @Test
    fun formatDraftPartsPadsFields() {
        assertEquals(Triple("00", "00", "00"), formatDraftParts(Duration.ZERO))
        assertEquals(Triple("01", "09", "05"), formatDraftParts(Duration.ofSeconds(3600 + 540 + 5)))
    }
}
