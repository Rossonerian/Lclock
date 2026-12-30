package app.lclock.ui

import app.lclock.core.Lap
import app.lclock.ui.screens.LapExtremes
import app.lclock.ui.screens.LapTag
import app.lclock.ui.screens.computeLapExtremes
import app.lclock.ui.screens.currentLapElapsed
import app.lclock.ui.screens.formatStopwatchContentDescription
import app.lclock.ui.screens.formatStopwatchDuration
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LapSummaryTest {
    @Test
    fun emptyLapsMarksNone() {
        val extremes = computeLapExtremes(emptyList())
        assertEquals(LapExtremes(null, null), extremes)
    }

    @Test
    fun singleLapMarksNone() {
        val laps = listOf(Lap(index = 1, split = Duration.ofSeconds(5), total = Duration.ofSeconds(5)))
        val extremes = computeLapExtremes(laps)
        assertEquals(LapExtremes(null, null), extremes)
        assertNull(extremes.tagFor(1))
    }

    @Test
    fun equalLapsMarkNone() {
        val laps = listOf(
            Lap(index = 3, split = Duration.ofSeconds(10), total = Duration.ofSeconds(30)),
            Lap(index = 2, split = Duration.ofSeconds(10), total = Duration.ofSeconds(20)),
            Lap(index = 1, split = Duration.ofSeconds(10), total = Duration.ofSeconds(10)),
        )
        val extremes = computeLapExtremes(laps)
        assertEquals(LapExtremes(null, null), extremes)
        assertNull(extremes.tagFor(1))
        assertNull(extremes.tagFor(2))
        assertNull(extremes.tagFor(3))
    }

    @Test
    fun distinctLapsMarkFastestAndSlowest() {
        val laps = listOf(
            Lap(index = 3, split = Duration.ofSeconds(12), total = Duration.ofSeconds(30)),
            Lap(index = 2, split = Duration.ofSeconds(8), total = Duration.ofSeconds(18)),
            Lap(index = 1, split = Duration.ofSeconds(10), total = Duration.ofSeconds(10)),
        )
        val extremes = computeLapExtremes(laps)
        assertEquals(2, extremes.fastestIndex)
        assertEquals(3, extremes.slowestIndex)
        assertEquals(LapTag.FASTEST, extremes.tagFor(2))
        assertEquals(LapTag.SLOWEST, extremes.tagFor(3))
        assertNull(extremes.tagFor(1))
    }

    @Test
    fun currentLapElapsedSubtractsCompletedTotalAndClampsAtZero() {
        val laps = listOf(
            Lap(index = 2, split = Duration.ofSeconds(4), total = Duration.ofSeconds(10)),
            Lap(index = 1, split = Duration.ofSeconds(6), total = Duration.ofSeconds(6)),
        )
        assertEquals(Duration.ofSeconds(3), currentLapElapsed(Duration.ofSeconds(13), laps))
        assertEquals(Duration.ZERO, currentLapElapsed(Duration.ofSeconds(8), laps))
        assertEquals(Duration.ofSeconds(5), currentLapElapsed(Duration.ofSeconds(5), emptyList()))
    }

    @Test
    fun formatStopwatchDurationFormatsSubHourAndHourReadings() {
        assertEquals("00:00.00", formatStopwatchDuration(Duration.ZERO))
        assertEquals("01:05.42", formatStopwatchDuration(Duration.ofMillis(65_429)))
        assertEquals("01:02:03", formatStopwatchDuration(Duration.ofHours(1).plusMinutes(2).plusSeconds(3)))
    }

    @Test
    fun contentDescriptionOmitsHundredths() {
        assertEquals("Stopwatch, 0 seconds", formatStopwatchContentDescription(Duration.ofMillis(450)))
        assertEquals("Stopwatch, 2 minutes 5 seconds", formatStopwatchContentDescription(Duration.ofSeconds(125)))
        assertEquals(
            "Stopwatch, 1 hours 2 minutes 3 seconds",
            formatStopwatchContentDescription(Duration.ofHours(1).plusMinutes(2).plusSeconds(3)),
        )
    }
}
