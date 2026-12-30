package app.lclock.data

import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Test

class BootRecoveryExpiredTimersTest {
    private fun timer(id: Long, state: TimerState) = ClockTimer(
        id = id,
        label = "Timer $id",
        total = Duration.ofMinutes(5),
        state = state,
        deadlineWallMillis = 123456L + id,
    )

    @Test
    fun returnsOnlyTimersThatTransitionedFromRunningToFinished() {
        val before = listOf(
            timer(1L, TimerState.RUNNING),
            timer(2L, TimerState.FINISHED),
            timer(3L, TimerState.PAUSED),
            timer(4L, TimerState.RUNNING),
        )
        val after = listOf(
            timer(1L, TimerState.FINISHED),
            timer(2L, TimerState.FINISHED),
            timer(3L, TimerState.PAUSED),
            timer(4L, TimerState.RUNNING),
        )

        val expired = expiredTimersAfterBoot(before, after)
        assertEquals(listOf(1L), expired.map { it.id })
    }
}
