package app.lclock.data

import app.lclock.core.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

class AlarmRecoveryTest {

    @Test
    fun noSeedAlarmIsEnabled() {
        assertEquals(3, SEED_ALARMS.size)
        assertTrue(SEED_ALARMS.none { it.enabled })
    }

    @Test
    fun parseAlarmsSkipsBadRecordBetweenGoodOnesInOrder() {
        val first = Alarm(10L, LocalTime.of(6, 30), "First", setOf(DayOfWeek.MONDAY))
        val second = Alarm(20L, LocalTime.of(7, 45), "Second", setOf(DayOfWeek.FRIDAY), enabled = false)
        val firstJson = encodeAlarms(listOf(first)).removePrefix("[").removeSuffix("]")
        val secondJson = encodeAlarms(listOf(second)).removePrefix("[").removeSuffix("]")
        val combined = """[$firstJson,{"id":"bad","days":[]},$secondJson]"""

        assertEquals(listOf(first, second), parseAlarms(combined))
    }

    @Test
    fun directBootDecodeSkipsBadRecordBetweenGoodOnesInOrder() {
        val first = Alarm(10L, LocalTime.of(6, 30), "First", setOf(DayOfWeek.MONDAY))
        val second = Alarm(20L, LocalTime.of(7, 45), "Second", setOf(DayOfWeek.FRIDAY), enabled = true)
        val firstJson = DirectBootAlarmStore.encode(listOf(first)).removePrefix("[").removeSuffix("]")
        val secondJson = DirectBootAlarmStore.encode(listOf(second)).removePrefix("[").removeSuffix("]")
        val combined = """[$firstJson,{"broken":true},$secondJson]"""

        assertEquals(listOf(first, second), DirectBootAlarmStore.decode(combined))
    }

    @Test
    fun nonJsonGivesEmptyList() {
        assertEquals(emptyList<Alarm>(), parseAlarms("not-json"))
        assertEquals(emptyList<Alarm>(), parseAlarms("""{"not":"array"}"""))
        assertEquals(emptyList<Alarm>(), DirectBootAlarmStore.decode("not-json"))
        assertEquals(emptyList<Alarm>(), DirectBootAlarmStore.decode("""{"not":"array"}"""))
    }

    @Test
    fun fallbackReturnsMirrorWhenFlagSetAndSeedsWhenUnset() {
        val mirror = listOf(Alarm(99L, LocalTime.of(9, 0), "Mirror", enabled = true))

        assertEquals(
            mirror,
            selectMissingAlarmsFallback(
                recoveredFromCorruption = true,
                readMirror = { mirror },
            ),
        )
        assertEquals(
            SEED_ALARMS,
            selectMissingAlarmsFallback(
                recoveredFromCorruption = false,
                readMirror = { error("mirror should not be read when flag is unset") },
            ),
        )
    }
}
