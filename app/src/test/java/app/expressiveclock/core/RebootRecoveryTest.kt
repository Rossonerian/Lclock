package app.expressiveclock.core

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RebootRecoveryTest {

    @Test
    fun sameBootIgnoresWallClockForwardAndBackward() {
        val running = ClockTimer(
            id = 1L,
            label = "Pasta",
            total = Duration.ofMinutes(10),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 650_000L,
            bootCount = 7,
            deadlineWallMillis = 1_700_000_000_000L,
        )

        val wallForward = running.recoverAfterBoot(
            currentBootCount = 7,
            nowElapsedMillis = 50_000L,
            nowWallMillis = 1_800_000_000_000L,
        )
        assertSame(running, wallForward)

        val wallBackward = running.recoverAfterBoot(
            currentBootCount = 7,
            nowElapsedMillis = 50_000L,
            nowWallMillis = 1_000_000_000_000L,
        )
        assertSame(running, wallBackward)
    }

    @Test
    fun nonRunningTimersAreUnchangedAcrossReboot() {
        val paused = ClockTimer(
            id = 2L,
            label = "Paused",
            total = Duration.ofMinutes(5),
            state = TimerState.PAUSED,
            pausedRemaining = Duration.ofMinutes(3),
            bootCount = 4,
        )
        assertSame(paused, paused.recoverAfterBoot(currentBootCount = 5, nowElapsedMillis = 1_000L, nowWallMillis = 2_000L))

        val idle = ClockTimer(id = 3L, label = "Idle", total = Duration.ofMinutes(5), state = TimerState.IDLE, bootCount = 4)
        assertSame(idle, idle.recoverAfterBoot(currentBootCount = 5, nowElapsedMillis = 1_000L, nowWallMillis = 2_000L))

        val finished = ClockTimer(
            id = 4L,
            label = "Done",
            total = Duration.ofMinutes(5),
            state = TimerState.FINISHED,
            pausedRemaining = Duration.ZERO,
            bootCount = 4,
        )
        assertSame(finished, finished.recoverAfterBoot(currentBootCount = 5, nowElapsedMillis = 1_000L, nowWallMillis = 2_000L))
    }

    @Test
    fun rebootWithRemainingTimeRecomputesElapsedDeadline() {
        val running = ClockTimer(
            id = 10L,
            label = "Tea",
            total = Duration.ofMinutes(10),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 999_999L,
            bootCount = 7,
            deadlineWallMillis = 1_600_000L,
        )

        val recovered = running.recoverAfterBoot(
            currentBootCount = 8,
            nowElapsedMillis = 5_000L,
            nowWallMillis = 1_300_000L,
        )

        assertEquals(TimerState.RUNNING, recovered.state)
        assertEquals(8, recovered.bootCount)
        assertEquals(305_000L, recovered.deadlineElapsedMillis)
        assertEquals(1_600_000L, recovered.deadlineWallMillis)
        assertEquals(Duration.ofSeconds(300), recovered.remaining(5_000L))
    }

    @Test
    fun rebootPastDeadlineClampsToFinished() {
        val running = ClockTimer(
            id = 11L,
            label = "Laundry",
            total = Duration.ofMinutes(30),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 1_900_000L,
            bootCount = 7,
            deadlineWallMillis = 1_000_000L,
        )

        val atDeadline = running.recoverAfterBoot(currentBootCount = 8, nowElapsedMillis = 2_000L, nowWallMillis = 1_000_000L)
        assertEquals(TimerState.FINISHED, atDeadline.state)
        assertEquals(Duration.ZERO, atDeadline.pausedRemaining)
        assertEquals(8, atDeadline.bootCount)

        val pastDeadline = running.recoverAfterBoot(currentBootCount = 8, nowElapsedMillis = 2_000L, nowWallMillis = 1_500_000L)
        assertEquals(TimerState.FINISHED, pastDeadline.state)
        assertEquals(Duration.ZERO, pastDeadline.pausedRemaining)
        assertEquals(8, pastDeadline.bootCount)
    }

    @Test
    fun rebootWithWallClockMovedBackClampsRemainingToTotal() {
        val running = ClockTimer(
            id = 12L,
            label = "Bread",
            total = Duration.ofMinutes(5),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 400_000L,
            bootCount = 7,
            deadlineWallMillis = 1_300_000L,
        )

        val recovered = running.recoverAfterBoot(
            currentBootCount = 8,
            nowElapsedMillis = 10_000L,
            nowWallMillis = 500_000L, // 800s before deadlineWallMillis, exceeding 300s total
        )

        assertEquals(TimerState.RUNNING, recovered.state)
        assertEquals(8, recovered.bootCount)
        assertEquals(310_000L, recovered.deadlineElapsedMillis)
        assertEquals(800_000L, recovered.deadlineWallMillis)
        assertEquals(Duration.ofMinutes(5), recovered.remaining(10_000L))
    }

    @Test
    fun pauseAndResumeTrackBootCountAndWallDeadline() {
        val started = ClockTimer(
            id = 13L,
            label = "Run",
            total = Duration.ofSeconds(90),
            state = TimerState.RUNNING,
            deadlineElapsedMillis = 100_000L,
            bootCount = 3,
            deadlineWallMillis = 2_000_000L,
        )

        val paused = started.pausedAt(nowElapsedMillis = 40_000L, bootCount = 3)
        assertEquals(TimerState.PAUSED, paused.state)
        assertEquals(Duration.ofSeconds(60), paused.pausedRemaining)
        assertEquals(0L, paused.deadlineWallMillis)
        assertEquals(3, paused.bootCount)

        val resumed = paused.resumedAt(nowElapsedMillis = 5_000L, nowWallMillis = 3_000_000L, bootCount = 4)
        assertEquals(TimerState.RUNNING, resumed.state)
        assertEquals(65_000L, resumed.deadlineElapsedMillis)
        assertEquals(3_060_000L, resumed.deadlineWallMillis)
        assertEquals(4, resumed.bootCount)
    }

    @Test
    fun stopwatchSameBootRemainsRunning() {
        val sw = Stopwatch(
            running = true,
            startedAtElapsed = 10_000L,
            accumulated = Duration.ofSeconds(15),
            bootCount = 5,
        )
        assertSame(sw, sw.recoverAfterBoot(currentBootCount = 5))
    }

    @Test
    fun stopwatchPausedAcrossRebootDoesNotMarkRecovered() {
        val sw = Stopwatch(
            running = false,
            accumulated = Duration.ofSeconds(42),
            laps = listOf(Lap(1, Duration.ofSeconds(42), Duration.ofSeconds(42))),
            bootCount = 5,
        )
        assertSame(sw, sw.recoverAfterBoot(currentBootCount = 6))
        assertFalse(sw.recoverAfterBoot(currentBootCount = 6).recoveredFromReboot)
    }

    @Test
    fun stopwatchRunningAcrossRebootPausesHonestlyKeepingAccumulatedAndLaps() {
        val laps = listOf(
            Lap(2, Duration.ofSeconds(20), Duration.ofSeconds(45)),
            Lap(1, Duration.ofSeconds(25), Duration.ofSeconds(25)),
        )
        val sw = Stopwatch(
            running = true,
            startedAtElapsed = 80_000L,
            accumulated = Duration.ofSeconds(45),
            laps = laps,
            bootCount = 5,
        )

        val recovered = sw.recoverAfterBoot(currentBootCount = 6)

        assertFalse(recovered.running)
        assertTrue(recovered.recoveredFromReboot)
        assertEquals(6, recovered.bootCount)
        assertEquals(Duration.ofSeconds(45), recovered.accumulated)
        assertEquals(Duration.ofSeconds(45), recovered.elapsed(nowElapsedMillis = 1_000L))
        assertEquals(laps, recovered.laps)
        assertEquals(2, recovered.fastest)
        assertEquals(1, recovered.slowest)

        val resumed = recovered.toggledAt(nowElapsedMillis = 2_500L, bootCount = 6)
        assertTrue(resumed.running)
        assertFalse(resumed.recoveredFromReboot)
        assertEquals(2_500L, resumed.startedAtElapsed)
        assertEquals(Duration.ofSeconds(50), resumed.elapsed(nowElapsedMillis = 7_500L))

        val pausedAgain = resumed.toggledAt(nowElapsedMillis = 7_500L, bootCount = 6)
        assertFalse(pausedAgain.running)
        assertFalse(pausedAgain.recoveredFromReboot)
        assertEquals(Duration.ofSeconds(50), pausedAgain.accumulated)
    }
}
