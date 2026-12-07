package app.expressiveclock.alarm

import app.expressiveclock.core.Alarm
import app.expressiveclock.core.AlarmDateIssue
import app.expressiveclock.core.canEnable
import app.expressiveclock.core.dateIssue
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
import java.time.ZoneOffset
import java.time.ZonedDateTime

class AlarmScheduleDstAndWeekdaysTest {

    @Test
    fun newYorkSpringGapShiftsForwardAndPreservesWallTime() {
        val ny = ZoneId.of("America/New_York")
        val beforeGap = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, ny)
        val oneShotGap = Alarm(1, LocalTime.of(2, 30))
        val next = oneShotGap.nextFire(beforeGap)!!
        assertEquals(LocalDate.of(2026, 3, 8), next.toLocalDate())
        assertEquals(LocalTime.of(3, 30), next.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-4), next.offset)

        // Repeating alarm scheduled from evening before keeps 02:30 -> resolves to 03:30 EDT on gap day.
        val eveningBefore = ZonedDateTime.of(2026, 3, 7, 22, 0, 0, 0, ny)
        val daily = Alarm(2, LocalTime.of(2, 30), days = DayOfWeek.entries.toSet())
        val nextDaily = daily.nextFire(eveningBefore)!!
        assertEquals(LocalDate.of(2026, 3, 8), nextDaily.toLocalDate())
        assertEquals(LocalTime.of(3, 30), nextDaily.toLocalTime())
    }

    @Test
    fun newYorkFallOverlapFiresAtEarlierOffsetAndDoesNotRepeatSameDay() {
        val ny = ZoneId.of("America/New_York")
        val beforeOverlap = ZonedDateTime.of(2026, 11, 1, 0, 45, 0, 0, ny)
        val daily = Alarm(3, LocalTime.of(1, 30), days = DayOfWeek.entries.toSet())
        val first = daily.nextFire(beforeOverlap)!!
        assertEquals(LocalDate.of(2026, 11, 1), first.toLocalDate())
        assertEquals(LocalTime.of(1, 30), first.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-4), first.offset)

        // After first 01:30 EDT occurrence is consumed, second 01:30 EST is skipped until Nov 2.
        val duringSecondHour = ZonedDateTime.of(2026, 11, 1, 1, 15, 0, 0, ny).withLaterOffsetAtOverlap()
        val consumed = daily.copy(
            skippedOccurrenceMillis = first.toInstant().toEpochMilli(),
            skippedOccurrenceDate = first.toLocalDate(),
        )
        val afterConsume = consumed.nextFire(duringSecondHour)!!
        assertEquals(LocalDate.of(2026, 11, 2), afterConsume.toLocalDate())
        assertEquals(LocalTime.of(1, 30), afterConsume.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-5), afterConsume.offset)
    }

    @Test
    fun londonSpringGapAndFallOverlap() {
        val london = ZoneId.of("Europe/London")
        // UK clocks jump 01:00 GMT -> 02:00 BST on 2026-03-29.
        val beforeGap = ZonedDateTime.of(2026, 3, 29, 0, 45, 0, 0, london)
        val gapAlarm = Alarm(4, LocalTime.of(1, 30))
        val gapFire = gapAlarm.nextFire(beforeGap)!!
        assertEquals(LocalDate.of(2026, 3, 29), gapFire.toLocalDate())
        assertEquals(LocalTime.of(2, 30), gapFire.toLocalTime())
        assertEquals(ZoneOffset.ofHours(1), gapFire.offset)

        // UK clocks fall back 02:00 BST -> 01:00 GMT on 2026-10-25.
        val beforeOverlap = ZonedDateTime.of(2026, 10, 25, 0, 30, 0, 0, london)
        val overlapAlarm = Alarm(5, LocalTime.of(1, 30), days = setOf(DayOfWeek.SUNDAY))
        val first = overlapAlarm.nextFire(beforeOverlap)!!
        assertEquals(ZoneOffset.ofHours(1), first.offset)

        val duringGmtHour = ZonedDateTime.of(2026, 10, 25, 1, 10, 0, 0, london).withLaterOffsetAtOverlap()
        val consumed = overlapAlarm.copy(
            skippedOccurrenceMillis = first.toInstant().toEpochMilli(),
            skippedOccurrenceDate = first.toLocalDate(),
        )
        val nextWeek = consumed.nextFire(duringGmtHour)!!
        assertEquals(LocalDate.of(2026, 11, 1), nextWeek.toLocalDate())
        assertEquals(ZoneOffset.UTC, nextWeek.offset)
    }

    @Test
    fun lordHoweHalfHourGapAndOverlap() {
        val lh = ZoneId.of("Australia/Lord_Howe")
        // 2026-10-04: 02:00 +10:30 jumps 30 min to 02:30 +11:00.
        val beforeGap = ZonedDateTime.of(2026, 10, 4, 1, 50, 0, 0, lh)
        val gapAlarm = Alarm(6, LocalTime.of(2, 15))
        val gapFire = gapAlarm.nextFire(beforeGap)!!
        assertEquals(LocalDate.of(2026, 10, 4), gapFire.toLocalDate())
        assertEquals(LocalTime.of(2, 45), gapFire.toLocalTime())
        assertEquals(ZoneOffset.ofHoursMinutes(11, 0), gapFire.offset)

        // 2026-04-05: 02:00 +11:00 falls back 30 min to 01:30 +10:30 (overlap 01:30..02:00).
        val beforeOverlap = ZonedDateTime.of(2026, 4, 5, 1, 0, 0, 0, lh)
        val daily = Alarm(7, LocalTime.of(1, 45), days = DayOfWeek.entries.toSet())
        val first = daily.nextFire(beforeOverlap)!!
        assertEquals(ZoneOffset.ofHoursMinutes(11, 0), first.offset)

        val duringLater = ZonedDateTime.of(2026, 4, 5, 1, 35, 0, 0, lh).withLaterOffsetAtOverlap()
        val nextDay = daily.copy(
            skippedOccurrenceMillis = first.toInstant().toEpochMilli(),
            skippedOccurrenceDate = first.toLocalDate(),
        ).nextFire(duringLater)!!
        assertEquals(LocalDate.of(2026, 4, 6), nextDay.toLocalDate())
        assertEquals(ZoneOffset.ofHoursMinutes(10, 30), nextDay.offset)
    }

    @Test
    fun weekdayCombosRouteToNextMatchingDay() {
        val zone = ZoneId.of("America/New_York")
        // 2026-11-20 is Friday
        val fridayMorning = ZonedDateTime.of(2026, 11, 20, 6, 0, 0, 0, zone)
        val fridayAfter = ZonedDateTime.of(2026, 11, 20, 8, 0, 0, 0, zone)

        val weekdays = Alarm(10, LocalTime.of(7, 0), days = Alarm.WEEKDAYS)
        assertEquals(LocalDate.of(2026, 11, 20), weekdays.nextFire(fridayMorning)!!.toLocalDate())
        // Friday 08:00 skips Sat/Sun and lands on Monday 2026-11-23.
        assertEquals(LocalDate.of(2026, 11, 23), weekdays.nextFire(fridayAfter)!!.toLocalDate())
        assertEquals("Weekdays", weekdays.repeatLabel())

        val weekends = Alarm(11, LocalTime.of(9, 0), days = Alarm.WEEKENDS)
        assertEquals(LocalDate.of(2026, 11, 21), weekends.nextFire(fridayAfter)!!.toLocalDate())
        val sundayAfter = ZonedDateTime.of(2026, 11, 22, 10, 0, 0, 0, zone)
        assertEquals(LocalDate.of(2026, 11, 28), weekends.nextFire(sundayAfter)!!.toLocalDate())
        assertEquals("Weekends", weekends.repeatLabel())

        val mwf = Alarm(12, LocalTime.of(7, 0), days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))
        assertEquals("Mon, Wed, Fri", mwf.repeatLabel())
        val wedAfter = ZonedDateTime.of(2026, 11, 18, 7, 1, 0, 0, zone)
        assertEquals(LocalDate.of(2026, 11, 20), mwf.nextFire(wedAfter)!!.toLocalDate())

        val wedOnly = Alarm(13, LocalTime.of(7, 0), days = setOf(DayOfWeek.WEDNESDAY))
        assertEquals(LocalDate.of(2026, 11, 25), wedOnly.nextFire(wedAfter)!!.toLocalDate())
    }

    @Test
    fun oneTimePastFutureAndDisabled() {
        val zone = ZoneId.of("Europe/London")
        val now = ZonedDateTime.of(2026, 11, 16, 7, 0, 0, 0, zone)

        // Non-dated one-shot: future fires today, exact-now and past roll to tomorrow.
        assertEquals(LocalDate.of(2026, 11, 16), Alarm(20, LocalTime.of(7, 1)).nextFire(now)!!.toLocalDate())
        assertEquals(LocalDate.of(2026, 11, 17), Alarm(21, LocalTime.of(7, 0)).nextFire(now)!!.toLocalDate())
        assertEquals(LocalDate.of(2026, 11, 17), Alarm(22, LocalTime.of(6, 59)).nextFire(now)!!.toLocalDate())

        // Dated one-shot: future is valid, exact-now and past are rejected.
        val futureDated = Alarm(23, LocalTime.of(7, 1), specificDate = now.toLocalDate())
        assertNull(futureDated.dateIssue(now))
        assertTrue(futureDated.canEnable(now))
        assertNotNull(futureDated.nextFire(now))

        val exactDated = Alarm(24, LocalTime.of(7, 0), specificDate = now.toLocalDate())
        assertEquals(AlarmDateIssue.PAST_DATE, exactDated.dateIssue(now))
        assertFalse(exactDated.canEnable(now))
        assertNull(exactDated.nextFire(now))

        // Disabled alarm never schedules even if snoozedUntilMillis is in the future.
        val disabledSnoozed = Alarm(25, LocalTime.of(8, 0), enabled = false, snoozedUntilMillis = now.plusMinutes(10).toInstant().toEpochMilli())
        assertNull(disabledSnoozed.nextFire(now))
    }
}
