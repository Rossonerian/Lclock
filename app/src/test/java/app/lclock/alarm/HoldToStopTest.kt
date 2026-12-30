package app.lclock.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldToStopTest {

    @Test
    fun holdProgressScalesLinearlyAndClamps() {
        assertEquals(0f, holdProgress(-100L), 0.0001f)
        assertEquals(0f, holdProgress(0L), 0.0001f)
        assertEquals(0.25f, holdProgress(300L), 0.0001f)
        assertEquals(0.5f, holdProgress(600L), 0.0001f)
        assertEquals(1f, holdProgress(1200L), 0.0001f)
        assertEquals(1f, holdProgress(2000L), 0.0001f)
    }

    @Test
    fun isHoldDoneRequiresFullDuration() {
        assertFalse(isHoldDone(0L))
        assertFalse(isHoldDone(600L))
        assertFalse(isHoldDone(1199L))
        assertTrue(isHoldDone(1200L))
        assertTrue(isHoldDone(1500L))
    }

    @Test
    fun stateStartsAdvancesCompletesAndResets() {
        val initial = HoldToStopState()
        assertFalse(initial.isHolding)
        assertEquals(0f, initial.progress, 0.0001f)
        assertFalse(initial.isDone)

        val started = initial.start(nowMs = 10_000L)
        assertTrue(started.isHolding)
        assertEquals(0f, started.progress, 0.0001f)
        assertFalse(started.isDone)

        val halfway = started.advance(nowMs = 10_600L)
        assertTrue(halfway.isHolding)
        assertEquals(0.5f, halfway.progress, 0.0001f)
        assertFalse(halfway.isDone)

        val reset = halfway.reset()
        assertFalse(reset.isHolding)
        assertNull(reset.startTimeMs)
        assertEquals(0L, reset.elapsedMs)
        assertEquals(0f, reset.progress, 0.0001f)
        assertFalse(reset.isDone)

        // Advancing after reset does nothing.
        val afterResetAdvance = reset.advance(nowMs = 12_000L)
        assertFalse(afterResetAdvance.isHolding)
        assertEquals(0f, afterResetAdvance.progress, 0.0001f)

        val completed = started.advance(nowMs = 11_200L)
        assertEquals(1f, completed.progress, 0.0001f)
        assertTrue(completed.isDone)
    }

    @Test
    fun advanceClampsNegativeClockDeltaToZero() {
        val started = HoldToStopState().start(nowMs = 5_000L)
        val earlier = started.advance(nowMs = 4_900L)
        assertEquals(0L, earlier.elapsedMs)
        assertEquals(0f, earlier.progress, 0.0001f)
        assertFalse(earlier.isDone)
    }
}
