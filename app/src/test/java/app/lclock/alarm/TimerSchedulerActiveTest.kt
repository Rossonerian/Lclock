package app.lclock.alarm

import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import java.time.Duration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerSchedulerActiveTest {
    @Test
    fun resetPausedTimerIsExcludedFromActiveNotification() {
        val resetTimer = ClockTimer(
            id = 1L,
            label = "",
            total = Duration.ofMinutes(5),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofMinutes(5),
        )
        assertFalse(resetTimer.isActiveForNotification())
    }

    @Test
    fun runningAndMidwayPausedTimersAreActive() {
        val running = ClockTimer(
            id = 2L,
            label = "",
            total = Duration.ofMinutes(5),
            state = TimerState.RUNNING,
        )
        val pausedMidway = ClockTimer(
            id = 3L,
            label = "",
            total = Duration.ofMinutes(5),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofMinutes(3),
        )
        assertTrue(running.isActiveForNotification())
        assertTrue(pausedMidway.isActiveForNotification())
    }
}
