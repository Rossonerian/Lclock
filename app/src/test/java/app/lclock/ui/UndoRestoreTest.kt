package app.lclock.ui

import app.lclock.core.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class UndoRestoreTest {

    private data class Item(val id: Long, val name: String)

    @Test
    fun restoreKeepsOrderAtOriginalIndex() {
        val list = listOf(Item(1L, "First"), Item(3L, "Third"))
        val restored = list.restoreAt(Item(2L, "Second"), index = 1) { it.id }
        assertEquals(listOf(1L, 2L, 3L), restored.map { it.id })
    }

    @Test
    fun restoreAtZeroPrepends() {
        val list = listOf(Item(2L, "Second"), Item(3L, "Third"))
        val restored = list.restoreAt(Item(1L, "First"), index = 0) { it.id }
        assertEquals(listOf(1L, 2L, 3L), restored.map { it.id })
    }

    @Test
    fun restoreDoesNotDuplicateExistingId() {
        val original = Item(2L, "Existing")
        val list = listOf(Item(1L, "First"), original, Item(3L, "Third"))
        val restored = list.restoreAt(Item(2L, "Duplicate"), index = 0) { it.id }
        assertEquals(list, restored)
    }

    @Test
    fun restoreHandlesIndexPastEndAndNegativeIndex() {
        val list = listOf(Item(1L, "First"), Item(2L, "Second"))
        val appended = list.restoreAt(Item(3L, "Third"), index = 99) { it.id }
        assertEquals(listOf(1L, 2L, 3L), appended.map { it.id })

        val prepended = list.restoreAt(Item(0L, "Zero"), index = -5) { it.id }
        assertEquals(listOf(0L, 1L, 2L), prepended.map { it.id })
    }

    @Test
    fun restoredForTurnsOffPassedOneTimeDateAlarm() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(LocalDate.of(2026, 6, 15), LocalTime.of(10, 0), zone)
        val pastAlarm = Alarm(
            id = 10L,
            time = LocalTime.of(9, 0),
            enabled = true,
            specificDate = LocalDate.of(2026, 6, 15),
        )
        val futureAlarm = Alarm(
            id = 11L,
            time = LocalTime.of(11, 0),
            enabled = true,
            specificDate = LocalDate.of(2026, 6, 15),
        )

        assertFalse(pastAlarm.restoredFor(now).enabled)
        assertTrue(futureAlarm.restoredFor(now).enabled)
    }
}
