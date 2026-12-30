package app.lclock.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassTimePickerTest {
    @Test
    fun typingIntoFullFieldStartsOverWithTypedDigit() {
        val afterTwo = nextTimeDigits(previous = "07", raw = "072", cursor = 3, range = 0..23)
        assertEquals("2", afterTwo)
        val afterOne = nextTimeDigits(previous = afterTwo, raw = "21", cursor = 2, range = 0..23)
        assertEquals("21", afterOne)
    }

    @Test
    fun outOfRangeTwoDigitsKeepsPrevious() {
        assertEquals("2", nextTimeDigits(previous = "2", raw = "25", cursor = 2, range = 0..23))
    }

    @Test
    fun minuteOver59KeepsSingleDigit() {
        val afterSeven = nextTimeDigits(previous = "07", raw = "077", cursor = 3, range = 0..59)
        assertEquals("7", afterSeven)
        assertEquals("7", nextTimeDigits(previous = afterSeven, raw = "75", cursor = 2, range = 0..59))
    }

    @Test
    fun emptyIsAccepted() {
        assertEquals("", nextTimeDigits(previous = "07", raw = "", cursor = 0, range = 0..23))
    }

    @Test
    fun twelveHourLeadingZeroThenSevenIsAccepted() {
        val afterZero = nextTimeDigits(previous = "12", raw = "0", cursor = 1, range = 1..12)
        assertEquals("0", afterZero)
        assertEquals("07", nextTimeDigits(previous = afterZero, raw = "07", cursor = 2, range = 1..12))
    }
}
