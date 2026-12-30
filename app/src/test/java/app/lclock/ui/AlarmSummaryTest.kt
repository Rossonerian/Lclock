package app.lclock.ui

import app.lclock.core.Alarm
import app.lclock.ui.screens.buildAlarmSummary
import app.lclock.ui.screens.formatNextAlarmDay
import app.lclock.ui.screens.formatRingCountdown
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

class AlarmSummaryTest {
    private val zone = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 12, 30, 22, 24, 0, 0, zone)

    @Test
    fun noAlarmsOrAllDisabledReturnsAllOff() {
        val empty = buildAlarmSummary(emptyList(), now, use24h = true, locale = Locale.US)
        assertEquals("Nothing will ring", empty.lead)
        assertEquals("All off", empty.big)
        assertEquals("Turn on an alarm to set it", empty.next)

        val disabled = buildAlarmSummary(
            listOf(Alarm(id = 1L, time = LocalTime.of(6, 40), label = "Wake up", enabled = false)),
            now,
            use24h = true,
            locale = Locale.US,
        )
        assertEquals(empty, disabled)
    }

    @Test
    fun tomorrowMorningFormatsLeadBigAndNext() {
        val alarm = Alarm(id = 1L, time = LocalTime.of(6, 40), label = "Wake up", enabled = true)
        val summary = buildAlarmSummary(listOf(alarm), now, use24h = true, locale = Locale.US)

        assertEquals("Rings in", summary.lead)
        assertEquals("8 h 16 min", summary.big)
        assertEquals("Wake up, tomorrow at 06:40", summary.next)
    }

    @Test
    fun underAMinuteFormatsLessThanAMinute() {
        assertEquals("Less than a minute", formatRingCountdown(Duration.ofSeconds(45)))
        assertEquals("Less than a minute", formatRingCountdown(Duration.ZERO))
    }

    @Test
    fun todayAndWeekdayNamesAreFormattedCorrectly() {
        val today = LocalDate.of(2026, 12, 30) // Wednesday
        assertEquals("today", formatNextAlarmDay(today, today, Locale.US))
        assertEquals("tomorrow", formatNextAlarmDay(today, today.plusDays(1), Locale.US))
        assertEquals("Friday", formatNextAlarmDay(today, today.plusDays(2), Locale.US))
    }

    @Test
    fun multiDayAlarmIncludesDaysHoursAndMinutes() {
        val alarm = Alarm(
            id = 2L,
            time = LocalTime.of(7, 30),
            label = "Run",
            days = setOf(DayOfWeek.SATURDAY),
            enabled = true,
        )
        // 2026-12-30 22:24 (Wed) -> 2027-01-02 07:30 (Sat) = 2 d 9 h 6 min
        val summary = buildAlarmSummary(listOf(alarm), now, use24h = true, locale = Locale.US)
        assertEquals("Rings in", summary.lead)
        assertEquals("2 d 9 h 6 min", summary.big)
        assertEquals("Run, Saturday at 07:30", summary.next)
    }

    @Test
    fun blankLabelCapitalizesDayWordAndPicksEarliestEnabled() {
        val later = Alarm(id = 1L, time = LocalTime.of(9, 0), label = "Later", enabled = true)
        val earlier = Alarm(id = 2L, time = LocalTime.of(23, 10), label = "", enabled = true)
        val summary = buildAlarmSummary(listOf(later, earlier), now, use24h = false, locale = Locale.US)

        assertEquals("Rings in", summary.lead)
        assertEquals("46 min", summary.big)
        assertEquals("Today at 11:10 PM", summary.next)
    }
}
