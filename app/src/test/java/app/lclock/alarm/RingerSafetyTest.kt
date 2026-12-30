package app.lclock.alarm

import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration

class RingerSafetyTest {

    private val finishedTimer = ClockTimer(
        id = 10L,
        label = "Pasta",
        total = Duration.ofMinutes(5),
        state = TimerState.FINISHED,
    )
    private val runningTimer = ClockTimer(
        id = 20L,
        label = "Tea",
        total = Duration.ofMinutes(3),
        state = TimerState.RUNNING,
    )

    @Test
    fun withoutTimerRemovesValidIdOnly() {
        val timers = listOf(finishedTimer, runningTimer)
        assertEquals(listOf(runningTimer), timers.withoutTimer(10L))
    }

    @Test
    fun withoutTimerLeavesListUnchangedForMissingOrNonPositiveId() {
        val timers = listOf(finishedTimer, runningTimer)
        assertEquals(timers, timers.withoutTimer(0L))
        assertEquals(timers, timers.withoutTimer(-1L))
    }

    @Test
    fun missedByReplacementReturnsNullWhenNothingRinging() {
        val next = Ringing(id = 1L, isTimer = false, label = "Wake", startedAtMillis = 1000L)
        assertNull(missedByReplacement(null, next))
    }

    @Test
    fun missedByReplacementReturnsNullForSameItem() {
        val current = Ringing(id = 1L, isTimer = false, label = "Wake", startedAtMillis = 1000L)
        val next = Ringing(id = 1L, isTimer = false, label = "Wake", startedAtMillis = 2000L)
        assertNull(missedByReplacement(current, next))
    }

    @Test
    fun missedByReplacementReturnsCurrentForDifferentAlarm() {
        val current = Ringing(id = 1L, isTimer = false, label = "First", startedAtMillis = 1000L)
        val next = Ringing(id = 2L, isTimer = false, label = "Second", startedAtMillis = 2000L)
        assertEquals(current, missedByReplacement(current, next))
    }

    @Test
    fun missedByReplacementReturnsCurrentForAlarmVsTimerWithSameId() {
        val current = Ringing(id = 1L, isTimer = false, label = "Alarm", startedAtMillis = 1000L)
        val next = Ringing(id = 1L, isTimer = true, label = "Timer", startedAtMillis = 2000L)
        assertEquals(current, missedByReplacement(current, next))
    }
}
