package app.lclock.core

import app.lclock.alarm.TimerScheduler
import app.lclock.data.encodeTimers
import app.lclock.data.parseTimers
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConcurrentTimersTest {

    @Test
    fun concurrentTimerRequestCodesAreDistinctFromAlarmsAndEachOther() {
        val code1 = TimerScheduler.requestCodeFor(101L)
        val code2 = TimerScheduler.requestCodeFor(102L)
        assertNotEquals(code1, code2)
        assertNotEquals(101, code1)
        assertNotEquals(102, code2)
    }

    @Test
    fun recoverAllAfterBootHandlesMixedStatesIndependently() {
        val expired = ClockTimer(
            id = 1L,
            label = "Tea",
            total = Duration.ofMinutes(3),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 200_000L,
            bootCount = 1,
            deadlineWallMillis = 1_000_000L,
        )
        val stillRunning = ClockTimer(
            id = 2L,
            label = "Pasta",
            total = Duration.ofMinutes(10),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 700_000L,
            bootCount = 1,
            deadlineWallMillis = 1_500_000L,
        )
        val paused = ClockTimer(
            id = 3L,
            label = "Rest",
            total = Duration.ofMinutes(5),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofMinutes(2),
            bootCount = 1,
        )

        val recovered = listOf(expired, stillRunning, paused).recoverAllAfterBoot(
            currentBootCount = 2,
            nowElapsedMillis = 5_000L,
            nowWallMillis = 1_200_000L,
        )

        assertEquals(TimerState.FINISHED, recovered[0].state)
        assertEquals(Duration.ZERO, recovered[0].pausedRemaining)

        assertEquals(TimerState.RUNNING, recovered[1].state)
        assertEquals(305_000L, recovered[1].deadlineElapsedMillis)
        assertEquals(2, recovered[1].bootCount)

        assertEquals(TimerState.PAUSED, recovered[2].state)
        assertEquals(Duration.ofMinutes(2), recovered[2].pausedRemaining)
    }

    @Test
    fun nextExpiringSelectsEarliestRunningTimerOnly() {
        val paused = ClockTimer(id = 1L, label = "Paused", total = Duration.ofMinutes(1), state = TimerState.PAUSED)
        val later = ClockTimer(id = 2L, label = "Later", total = Duration.ofMinutes(5), state = TimerState.RUNNING, deadlineElapsedMillis = 500_000L)
        val sooner = ClockTimer(id = 3L, label = "Sooner", total = Duration.ofMinutes(2), state = TimerState.RUNNING, deadlineElapsedMillis = 120_000L)

        assertEquals(3L, listOf(paused, later, sooner).nextExpiring(50_000L)?.id)
        assertNull(listOf(paused).nextExpiring(50_000L))
    }

    @Test
    fun timersJsonListRoundTripsAllFields() {
        val list = listOf(
            ClockTimer(
                id = 10L,
                label = "Eggs",
                total = Duration.ofMinutes(6),
                state = TimerState.RUNNING,
                deadlineElapsedMillis = 90_000L,
                bootCount = 4,
                deadlineWallMillis = 2_000_000L,
                soundUri = "content://ringtone/1",
                vibrate = false,
                createdAtWallMillis = 1_640_000L,
            ),
            ClockTimer(
                id = 11L,
                label = "Steep",
                total = Duration.ofMinutes(4),
                state = TimerState.PAUSED,
                pausedRemaining = Duration.ofSeconds(90),
            ),
        )
        val parsed = parseTimers(encodeTimers(list))
        assertEquals(list, parsed)
    }
}
