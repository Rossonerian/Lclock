package app.lclock

import app.lclock.alarm.Ringing
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingingScreenPolicyTest {
    private val alarm = Ringing(id = 1, isTimer = false, label = "Work", startedAtMillis = 0)

    @Test
    fun alarmWithoutNotificationOpensTheRingingScreen() {
        assertTrue(mustOpenRingingScreen(alarm, notificationVisible = false))
    }

    @Test
    fun visibleNotificationKeepsItsOwnButtons() {
        assertFalse(mustOpenRingingScreen(alarm, notificationVisible = true))
    }

    @Test
    fun timersAndSilenceDoNotOpenIt() {
        assertFalse(mustOpenRingingScreen(alarm.copy(isTimer = true), notificationVisible = false))
        assertFalse(mustOpenRingingScreen(null, notificationVisible = false))
    }
}
