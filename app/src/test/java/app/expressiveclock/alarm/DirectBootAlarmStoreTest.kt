package app.expressiveclock.alarm

import app.expressiveclock.core.Alarm
import app.expressiveclock.data.DirectBootAlarmStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class DirectBootAlarmStoreTest {

    @Test
    fun codecRoundTripsAllAlarmFieldsIncludingGradualVolume() {
        val alarms = listOf(
            Alarm(
                id = 1L,
                time = LocalTime.of(6, 45),
                label = "Morning",
                days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                enabled = true,
                vibrate = true,
                gradualVolume = true,
                soundUri = "content://media/internal/audio/media/42",
                snoozedUntilMillis = 1_795_000_000_000L,
                skippedOccurrenceMillis = 1_794_999_400_000L,
                skippedOccurrenceDate = LocalDate.of(2026, 11, 16),
            ),
            Alarm(
                id = 2L,
                time = LocalTime.of(21, 15),
                label = "",
                days = emptySet(),
                enabled = false,
                vibrate = false,
                gradualVolume = false,
                soundUri = null,
                specificDate = LocalDate.of(2027, 6, 18),
            ),
        )

        val encoded = DirectBootAlarmStore.encode(alarms)
        val decoded = DirectBootAlarmStore.decode(encoded)
        assertEquals(alarms, decoded)
    }

    @Test
    fun codecHandlesNullBlankAndMalformedJsonGracefully() {
        assertEquals(emptyList<Alarm>(), DirectBootAlarmStore.decode(null))
        assertEquals(emptyList<Alarm>(), DirectBootAlarmStore.decode("   "))
        assertEquals(emptyList<Alarm>(), DirectBootAlarmStore.decode("{not-json"))
        assertEquals(emptyList<Alarm>(), DirectBootAlarmStore.decode("[{\"broken\":true}]"))
    }

    @Test
    fun codecPreservesInvalidSpecificDateAndNormalizesConflictingDays() {
        val mixed = Alarm(
            id = 3L,
            time = LocalTime.of(8, 0),
            days = setOf(DayOfWeek.TUESDAY),
            specificDate = LocalDate.of(2027, 3, 10),
        )
        val decodedMixed = DirectBootAlarmStore.decode(DirectBootAlarmStore.encode(listOf(mixed))).single()
        assertTrue(decodedMixed.days.isEmpty())
        assertEquals(LocalDate.of(2027, 3, 10), decodedMixed.specificDate)

        val badJson = DirectBootAlarmStore.encode(listOf(mixed)).replace("2027-03-10", "not-a-date")
        val decodedBad = DirectBootAlarmStore.decode(badJson).single()
        assertFalse(decodedBad.enabled)
        assertEquals("not-a-date", decodedBad.invalidSpecificDate)
    }

    @Test
    fun filterForDirectBootKeepsOnlyActiveOrSnoozedValidAlarms() {
        val active = Alarm(1L, LocalTime.of(7, 0), enabled = true)
        val disabled = Alarm(2L, LocalTime.of(8, 0), enabled = false)
        val snoozed = Alarm(3L, LocalTime.of(9, 0), enabled = false, snoozedUntilMillis = 1_795_000_000_000L)
        val invalidDate = Alarm(4L, LocalTime.of(10, 0), enabled = true, invalidSpecificDate = "bad")

        val filtered = DirectBootAlarmStore.filterForDirectBoot(listOf(active, disabled, snoozed, invalidDate))
        assertEquals(listOf(1L, 3L), filtered.map { it.id })
    }

    @Test
    fun reconcileLockedChangesAppliesLockedMutationsWhileKeepingOtherAlarms() {
        val unlocked = listOf(
            Alarm(1L, LocalTime.of(7, 0), enabled = true),
            Alarm(2L, LocalTime.of(8, 0), enabled = false),
            Alarm(3L, LocalTime.of(9, 0), days = Alarm.WEEKDAYS, enabled = true),
        )
        val locked = listOf(
            // Alarm 1 fired while locked (one-shot disabled + skippedOccurrenceMillis set).
            Alarm(1L, LocalTime.of(7, 0), enabled = false, skippedOccurrenceMillis = 12345L),
            // Alarm 3 was snoozed while locked.
            Alarm(3L, LocalTime.of(9, 0), days = Alarm.WEEKDAYS, enabled = true, snoozedUntilMillis = 67890L),
        )

        val reconciled = DirectBootAlarmStore.reconcileLockedChanges(unlocked, locked)
        assertEquals(3, reconciled.size)
        assertFalse(reconciled[0].enabled)
        assertEquals(12345L, reconciled[0].skippedOccurrenceMillis)
        assertFalse(reconciled[1].enabled)
        assertEquals(67890L, reconciled[2].snoozedUntilMillis)

        assertEquals(unlocked, DirectBootAlarmStore.reconcileLockedChanges(unlocked, emptyList()))
    }
}
