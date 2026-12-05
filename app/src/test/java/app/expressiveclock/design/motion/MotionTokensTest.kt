package app.expressiveclock.design.motion

import androidx.compose.animation.core.FastOutSlowInEasing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTokensTest {
    @Test
    fun springResponseSpeedIsOrderedSnappyThenSmoothThenGentle() {
        val snappy = MotionTokens.Snappy
        val smooth = MotionTokens.Smooth
        val gentle = MotionTokens.Gentle

        assertTrue(snappy.stiffness > smooth.stiffness)
        assertTrue(smooth.stiffness > gentle.stiffness)
        assertTrue(snappy.dampingRatio > smooth.dampingRatio)
        assertTrue(gentle.dampingRatio >= snappy.dampingRatio)
        assertTrue(snappy.dampingRatio < 1f && snappy.dampingRatio >= 0.8f) // low bounce
        assertTrue(gentle.dampingRatio >= 1f) // soft, never overshoots
    }

    @Test
    fun springSpecCarriesTokenParameters() {
        val spec = MotionTokens.Smooth.asSpringSpec<Float>()
        assertEquals(MotionTokens.Smooth.stiffness, spec.stiffness, 0f)
        assertEquals(MotionTokens.Smooth.dampingRatio, spec.dampingRatio, 0f)
    }

    @Test
    fun tweenDurationsAreDeliberateFiniteAndOrdered() {
        val short = MotionTokens.TweenShort
        val medium = MotionTokens.TweenMedium
        val long = MotionTokens.TweenLong

        assertEquals(90, short.durationMillis)
        assertEquals(220, medium.durationMillis)
        assertEquals(420, long.durationMillis)
        assertTrue(short.durationMillis < medium.durationMillis)
        assertTrue(medium.durationMillis < long.durationMillis)

        val spec = medium.asTweenSpec<Float>()
        assertEquals(medium.durationMillis, spec.durationMillis)
        assertSame(FastOutSlowInEasing, spec.easing)
    }
}
