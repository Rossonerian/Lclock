package app.expressiveclock.alarm

import app.expressiveclock.core.Alarm
import app.expressiveclock.core.canDeliverDateOccurrence
import app.expressiveclock.ui.screens.AlarmDegradation
import app.expressiveclock.ui.screens.primaryAlarmDegradation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmReliabilityStateTest {

    private val zone = ZoneId.of("America/New_York")
    private val now = ZonedDateTime.of(2026, 11, 16, 7, 0, 0, 0, zone)

    @Test
    fun oneShotFireIsIdempotentOnDuplicateDelivery() {
        val alarm = Alarm(1, LocalTime.of(7, 0))
        val at = alarm.nextFire(now.minusMinutes(1))!!.toInstant().toEpochMilli()

        val first = applyAlarmFire(listOf(alarm), id = 1L, at = at, now = now)
        assertNotNull(first.firingAlarm)
        assertFalse(first.expiredDate)
        val afterFirst = first.updatedAlarms.single()
        assertFalse(afterFirst.enabled)
        assertEquals(at, afterFirst.skippedOccurrenceMillis)
        assertNull(afterFirst.snoozedUntilMillis)

        val second = applyAlarmFire(first.updatedAlarms, id = 1L, at = at, now = now)
        assertNull(second.firingAlarm)
        assertFalse(second.expiredDate)
        assertEquals(first.updatedAlarms, second.updatedAlarms)
    }

    @Test
    fun repeatingFireConsumesTodayAndIsIdempotent() {
        val alarm = Alarm(2, LocalTime.of(7, 0), days = DayOfWeek.entries.toSet())
        val at = alarm.nextFire(now.minusMinutes(1))!!.toInstant().toEpochMilli()

        val first = applyAlarmFire(listOf(alarm), id = 2L, at = at, now = now)
        assertNotNull(first.firingAlarm)
        val updated = first.updatedAlarms.single()
        assertTrue(updated.enabled)
        assertEquals(at, updated.skippedOccurrenceMillis)
        assertEquals(now.toLocalDate(), updated.skippedOccurrenceDate)
        assertEquals(now.toLocalDate().plusDays(1), updated.nextFire(now)!!.toLocalDate())

        val duplicate = applyAlarmFire(first.updatedAlarms, id = 2L, at = at, now = now)
        assertNull(duplicate.firingAlarm)
        assertEquals(first.updatedAlarms, duplicate.updatedAlarms)
    }

    @Test
    fun snoozeFiresOnceClearsSnoozeAndStaysIdempotent() {
        val snoozeAt = now.plusMinutes(10).toInstant().toEpochMilli()
        val snoozedOneShot = Alarm(3, LocalTime.of(7, 0), enabled = true, snoozedUntilMillis = snoozeAt)

        val fireNow = now.plusMinutes(10)
        val first = applyAlarmFire(listOf(snoozedOneShot), id = 3L, at = snoozeAt, now = fireNow)
        assertNotNull(first.firingAlarm)
        val after = first.updatedAlarms.single()
        assertNull(after.snoozedUntilMillis)
        assertFalse(after.enabled)
        assertEquals(snoozeAt, after.skippedOccurrenceMillis)

        val second = applyAlarmFire(first.updatedAlarms, id = 3L, at = snoozeAt, now = fireNow)
        assertNull(second.firingAlarm)
    }

    @Test
    fun disabledAndStaleAlarmFiresAreIgnored() {
        val alarm = Alarm(4, LocalTime.of(7, 0), enabled = false)
        val at = now.toInstant().toEpochMilli()
        val disabledResult = applyAlarmFire(listOf(alarm), id = 4L, at = at, now = now)
        assertNull(disabledResult.firingAlarm)

        val enabledAlarm = alarm.copy(enabled = true)
        val staleAt = now.minusHours(1).toInstant().toEpochMilli()
        val staleResult = applyAlarmFire(listOf(enabledAlarm), id = 4L, at = staleAt, now = now)
        assertNull(staleResult.firingAlarm)
        assertEquals(listOf(enabledAlarm), staleResult.updatedAlarms)
    }

    @Test
    fun expiredDateAlarmDisablesWithoutRinging() {
        val alarm = Alarm(5, LocalTime.of(7, 0), specificDate = LocalDate.of(2026, 11, 15))
        val staleAt = ZonedDateTime.of(2026, 11, 15, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        // at <= 0 or matching when UpcomingAlarm.matches wouldn't match future; verify direct at = 0 expired path
        val result = applyAlarmFire(listOf(alarm), id = 5L, at = 0L, now = now)
        assertTrue(result.expiredDate)
        assertNull(result.firingAlarm)
        assertFalse(result.updatedAlarms.single().enabled)
        assertFalse(alarm.canDeliverDateOccurrence(staleAt, now))
    }

    @Test
    fun degradedBannerPrioritizesExactThenNotificationsThenFullScreen() {
        assertNull(primaryAlarmDegradation(canScheduleExact = true, notificationsEnabled = true, canUseFullScreenIntent = true))
        assertEquals(
            AlarmDegradation.EXACT_ALARM,
            primaryAlarmDegradation(canScheduleExact = false, notificationsEnabled = false, canUseFullScreenIntent = false),
        )
        assertEquals(
            AlarmDegradation.NOTIFICATIONS,
            primaryAlarmDegradation(canScheduleExact = true, notificationsEnabled = false, canUseFullScreenIntent = false),
        )
        assertEquals(
            AlarmDegradation.FULL_SCREEN_INTENT,
            primaryAlarmDegradation(canScheduleExact = true, notificationsEnabled = true, canUseFullScreenIntent = false),
        )
    }
}
