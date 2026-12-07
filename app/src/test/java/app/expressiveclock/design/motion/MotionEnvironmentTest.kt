package app.expressiveclock.design.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionEnvironmentTest {

    @Test
    fun rootWiringMapsSystemScaleToProvidedLevel() {
        val cases = listOf(
            0f to MotionEnvironment(MotionLevel.MINIMAL, false),
            0.5f to MotionEnvironment(MotionLevel.REDUCED, false),
            1f to MotionEnvironment(MotionLevel.STANDARD, true),
            2f to MotionEnvironment(MotionLevel.STANDARD, true),
        )
        cases.forEach { (scale, expected) ->
            assertEquals("scale=$scale", expected, resolveMotionEnvironment(scale))
        }
    }

    @Test
    fun userOverrideSurvivesRootWiringEvenAtZeroScale() {
        MotionLevel.entries.forEach { override ->
            listOf(0f, 0.5f, 1f).forEach { scale ->
                val environment = resolveMotionEnvironment(scale, override)
                assertEquals("scale=$scale override=$override", override, environment.level)
                assertEquals(
                    "scale=$scale override=$override",
                    override == MotionLevel.STANDARD,
                    environment.animateBackgroundDrift,
                )
            }
        }
    }

    @Test
    fun decorativeDriftOnlyAnimatedAtStandard() {
        assertTrue(animateBackgroundDrift(MotionLevel.STANDARD))
        assertFalse(animateBackgroundDrift(MotionLevel.REDUCED))
        assertFalse(animateBackgroundDrift(MotionLevel.MINIMAL))
    }
}
