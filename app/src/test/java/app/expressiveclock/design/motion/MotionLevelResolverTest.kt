package app.expressiveclock.design.motion

import org.junit.Assert.assertEquals
import org.junit.Test

class MotionLevelResolverTest {
    @Test
    fun systemScaleTruthTable() {
        val cases = listOf(
            0f to MotionLevel.MINIMAL,
            0.5f to MotionLevel.REDUCED,
            1f to MotionLevel.STANDARD,
            2f to MotionLevel.STANDARD,
            -1f to MotionLevel.MINIMAL, // defensive clamp: negative scale means no motion
        )
        cases.forEach { (scale, expected) ->
            assertEquals("scale=$scale", expected, resolveMotionLevel(scale))
        }
    }

    @Test
    fun userOverrideAlwaysWins() {
        MotionLevel.entries.forEach { override ->
            listOf(0f, 0.5f, 1f, 2f).forEach { scale ->
                assertEquals(
                    "scale=$scale override=$override",
                    override,
                    resolveMotionLevel(scale, override),
                )
            }
        }
    }
}
