package app.lclock.ui

import app.lclock.data.HourFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class HourFormatTest {
    @Test
    fun settingWinsOverThePhoneFormat() {
        for (system24h in listOf(true, false)) {
            assertEquals(false, HourFormat.H12.use24Hour(system24h))
            assertEquals(true, HourFormat.H24.use24Hour(system24h))
            assertEquals(system24h, HourFormat.SYSTEM.use24Hour(system24h))
        }
    }
}
