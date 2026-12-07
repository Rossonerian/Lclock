package app.expressiveclock.ui.screens

import androidx.compose.runtime.saveable.SaverScope
import app.expressiveclock.ui.Tab
import app.expressiveclock.ui.wideClockOverlayAlpha
import app.expressiveclock.ui.wideClockProgressForPage
import app.expressiveclock.ui.wideClockTranslationFraction
import app.expressiveclock.ui.wideClockWorldSelected
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId

class WideClockPagesTest {
    @Test fun windowDimensionsChooseLayoutWithoutDeviceIdentity() {
        assertFalse(useWideClockPages(420f, 900f, 1f))
        assertFalse(useWideClockPages(900f, 420f, 1f))
        assertFalse(useWideClockPages(680f, 900f, 1f))
        assertTrue(useWideClockPages(814f, 898f, 1f))
        assertTrue(useWideClockPages(898f, 814f, 1f))
    }

    @Test fun largeFontsFallBackBeforeCityColumnsBecomeTooNarrow() {
        assertFalse(useWideClockPages(814f, 898f, 2f))
        assertTrue(useWideClockPages(1300f, 898f, 2f))
    }

    @Test fun interruptedHandMovementSurvivesConfigurationStateRestore() {
        val now = 1_800_000_000_000L
        val motion = ClockHandMotion(ZoneId.of("Australia/Sydney"))
            .retarget(ZoneId.of("America/Los_Angeles"), now)
        val scope = object : SaverScope { override fun canBeSaved(value: Any) = true }
        val saved = with(ClockHandMotionSaver) { scope.save(motion) }!!
        val restored = ClockHandMotionSaver.restore(saved)!!
        assertEquals(motion, restored)
        assertEquals(motion.anglesAt(now + 230), restored.anglesAt(now + 230))
        val back = restored.retarget(ZoneId.of("Australia/Sydney"), now + 230)
        assertEquals(0f, shortestClockDelta(restored.anglesAt(now + 230).first, back.anglesAt(now + 230).first), .001f)
    }

    @Test fun sharedClockTracksClockAlarmsTimerPagesAccurately() {
        // Page 0 = Clock (WORLD): clock sits on the left pane (progress=1), worldSelected=true.
        assertTrue(wideClockWorldSelected(Tab.WORLD.ordinal))
        assertEquals(1f, wideClockProgressForPage(0f), 0.001f)
        assertEquals(0f, wideClockTranslationFraction(0f), 0.001f)
        assertEquals(1f, wideClockOverlayAlpha(0f), 0.001f)

        // Mid-swipe Clock -> Alarms (0.5): clock glides halfway without translating off-screen.
        assertEquals(0.5f, wideClockProgressForPage(0.5f), 0.001f)
        assertEquals(0f, wideClockTranslationFraction(0.5f), 0.001f)
        assertEquals(1f, wideClockOverlayAlpha(0.5f), 0.001f)

        // Page 1 = Alarms (ALARMS): clock sits on the right pane (progress=0), worldSelected=false.
        assertFalse(wideClockWorldSelected(Tab.ALARMS.ordinal))
        assertEquals(0f, wideClockProgressForPage(1f), 0.001f)
        assertEquals(0f, wideClockTranslationFraction(1f), 0.001f)
        assertEquals(1f, wideClockOverlayAlpha(1f), 0.001f)

        // Mid-swipe Alarms -> Timers (1.5): clock stays on right pane and slides off left.
        assertEquals(0f, wideClockProgressForPage(1.5f), 0.001f)
        assertEquals(0.5f, wideClockTranslationFraction(1.5f), 0.001f)
        assertEquals(1f, wideClockOverlayAlpha(1.5f), 0.001f)

        // Page 2+ = Timers/Stopwatch: clock host is hidden.
        assertFalse(wideClockWorldSelected(Tab.TIMERS.ordinal))
        assertFalse(wideClockWorldSelected(Tab.STOPWATCH.ordinal))
        assertEquals(0f, wideClockOverlayAlpha(2f), 0.001f)
        assertEquals(0f, wideClockOverlayAlpha(3f), 0.001f)
    }
}
