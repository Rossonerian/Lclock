package app.lclock.alarm

import app.lclock.core.Alarm
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmSnoozeMidnightTest {
    @Test
    fun snoozePastMidnightKeepsNextDayAlarm() {
        val zone = ZoneId.of("UTC")
        val dayD = LocalDate.of(2026, 6, 10)
        val dayDPlus1 = dayD.plusDays(1)
        val snoozeAt = ZonedDateTime.of(dayDPlus1.year, dayDPlus1.monthValue, dayDPlus1.dayOfMonth, 0, 5, 0, 0, zone)
            .toInstant()
            .toEpochMilli()

        val alarm = Alarm(
            id = 1L,
            time = LocalTime.of(23, 55),
            label = "",
            days = DayOfWeek.entries.toSet(),
            enabled = true,
            skippedOccurrenceDate = dayD,
            snoozedUntilMillis = snoozeAt,
        )

        val now = ZonedDateTime.of(dayDPlus1.year, dayDPlus1.monthValue, dayDPlus1.dayOfMonth, 0, 5, 0, 0, zone)
        val result = applyAlarmFire(listOf(alarm), id = 1L, at = snoozeAt, now = now)
        val updated = result.updatedAlarms.single()
        val expectedNext = ZonedDateTime.of(dayDPlus1.year, dayDPlus1.monthValue, dayDPlus1.dayOfMonth, 23, 55, 0, 0, zone)
        assertEquals(expectedNext, updated.nextFire(now))
    }
}
