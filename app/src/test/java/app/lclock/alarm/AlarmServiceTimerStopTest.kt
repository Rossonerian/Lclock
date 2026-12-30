package app.lclock.alarm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmServiceTimerStopTest {
    private val alarmRinging = Ringing(id = 10L, isTimer = false, label = "Wake", startedAtMillis = 1000L)
    private val timerRinging = Ringing(id = 42L, isTimer = true, label = "Tea", startedAtMillis = 1000L)

    @Test
    fun returnsFalseWhenRingingIsNullOrAlarm() {
        assertFalse(timerActionStopsRinger(null, 42L))
        assertFalse(timerActionStopsRinger(null, null))
        assertFalse(timerActionStopsRinger(alarmRinging, 10L))
        assertFalse(timerActionStopsRinger(alarmRinging, null))
    }

    @Test
    fun returnsTrueWhenTimerIdIsNullOrNonPositive() {
        assertTrue(timerActionStopsRinger(timerRinging, null))
        assertTrue(timerActionStopsRinger(timerRinging, 0L))
        assertTrue(timerActionStopsRinger(timerRinging, -1L))
    }

    @Test
    fun matchesSpecificTimerId() {
        assertTrue(timerActionStopsRinger(timerRinging, 42L))
        assertFalse(timerActionStopsRinger(timerRinging, 99L))
    }
}
