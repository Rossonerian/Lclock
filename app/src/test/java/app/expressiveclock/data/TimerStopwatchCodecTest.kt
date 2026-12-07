package app.expressiveclock.data

import app.expressiveclock.core.ClockTimer
import app.expressiveclock.core.Lap
import app.expressiveclock.core.Stopwatch
import app.expressiveclock.core.TimerState
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TimerStopwatchCodecTest {

    @Test
    fun timerRoundTripPreservesBootCountAndWallDeadline() {
        val timer = ClockTimer(
            id = 42L,
            label = "Bake",
            total = Duration.ofMinutes(25),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 123_456L,
            pausedRemaining = Duration.ofMinutes(12),
            bootCount = 9,
            deadlineWallMillis = 1_750_000_000_000L,
        )

        val decoded = parseTimer(encodeTimer(timer))
        assertEquals(timer, decoded)
    }

    @Test
    fun legacyTimerJsonDefaultsBootCountAndWallDeadline() {
        val legacy = """{"id":7,"label":"Tea","total":180000,"state":"RUNNING","deadline":95000,"paused":180000}"""
        val decoded = parseTimer(legacy)!!
        assertEquals(7L, decoded.id)
        assertEquals(TimerState.RUNNING, decoded.state)
        assertEquals(0, decoded.bootCount)
        assertEquals(0L, decoded.deadlineWallMillis)
    }

    @Test
    fun stopwatchRoundTripPreservesBootCountRecoveredFlagAndLaps() {
        val sw = Stopwatch(
            running = false,
            startedAtElapsed = 50_000L,
            accumulated = Duration.ofMillis(78_910L),
            laps = listOf(
                Lap(2, Duration.ofMillis(38_910L), Duration.ofMillis(78_910L)),
                Lap(1, Duration.ofMillis(40_000L), Duration.ofMillis(40_000L)),
            ),
            bootCount = 11,
            recoveredFromReboot = true,
        )

        val decoded = parseStopwatch(encodeStopwatch(sw))
        assertEquals(sw, decoded)
    }

    @Test
    fun legacyStopwatchJsonDefaultsBootCountAndRecoveredFlag() {
        val legacy = """{"running":true,"startedAt":12000,"accumulated":5000,"laps":[]}"""
        val decoded = parseStopwatch(legacy)
        assertEquals(true, decoded.running)
        assertEquals(12000L, decoded.startedAtElapsed)
        assertEquals(Duration.ofSeconds(5), decoded.accumulated)
        assertEquals(0, decoded.bootCount)
        assertFalse(decoded.recoveredFromReboot)
    }
}
