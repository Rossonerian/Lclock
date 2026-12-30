package app.lclock.alarm

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RingingBackdropTest {
    private val background = Color(0xFF0A0B0D)
    private val dateText = Color(0xFFC5C6D0)

    @Test
    fun lightContainerIsDarkenedUntilTheDateIsReadable() {
        val light = Color(0xFF7A91CA)
        assertTrue(textContrast(light, dateText) < 4.5f)
        assertTrue(textContrast(ringingCircleColor(light, background, dateText), dateText) >= 4.5f)
    }

    @Test
    fun usualDarkContainerIsLeftAsItIs() {
        val usual = Color(0xFF2D437B)
        assertEquals(usual, ringingCircleColor(usual, background, dateText))
    }

    @Test
    fun plainBackgroundIsUsedWhenNoBlendIsReadable() {
        val text = Color(0xFF777777)
        val container = Color(0xFF808080)
        val unreadable = Color(0xFF707070)
        assertEquals(unreadable, ringingCircleColor(container, unreadable, text))
    }
}
