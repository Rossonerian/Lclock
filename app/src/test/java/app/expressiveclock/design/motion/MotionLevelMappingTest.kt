package app.expressiveclock.design.motion

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionLevelMappingTest {
    @Test
    fun standardUsesTokensUnchanged() {
        val spring = motionSpring<Float>(MotionTokens.Smooth, MotionLevel.STANDARD) as SpringSpec<Float>
        assertEquals(MotionTokens.Smooth.stiffness, spring.stiffness, 0f)
        assertEquals(MotionTokens.Smooth.dampingRatio, spring.dampingRatio, 0f)

        val tween = motionTween<Float>(MotionTokens.TweenMedium, MotionLevel.STANDARD) as TweenSpec<Float>
        assertEquals(MotionTokens.TweenMedium.durationMillis, tween.durationMillis)
    }

    @Test
    fun reducedIsFasterAndBounceFree() {
        val spring = motionSpring<Float>(MotionTokens.Snappy, MotionLevel.REDUCED) as SpringSpec<Float>
        assertTrue(spring.stiffness > MotionTokens.Snappy.stiffness)
        assertEquals(1f, spring.dampingRatio, 0f)

        val tween = motionTween<Float>(MotionTokens.TweenLong, MotionLevel.REDUCED) as TweenSpec<Float>
        assertEquals(MotionTokens.TweenLong.durationMillis / 2, tween.durationMillis)
        assertTrue(tween.durationMillis in 1..MotionTokens.TweenLong.durationMillis)
    }

    @Test
    fun minimalRemovesDecorativeMotion() {
        assertTrue(
            motionSpring<Float>(MotionTokens.Smooth, MotionLevel.MINIMAL, MotionIntent.DECORATIVE)
                is SnapSpec<*>,
        )
        assertTrue(
            motionTween<Float>(MotionTokens.TweenLong, MotionLevel.MINIMAL, MotionIntent.DECORATIVE)
                is SnapSpec<*>,
        )
    }

    @Test
    fun minimalKeepsStateChangeFeedback() {
        val springFeedback = motionSpring<Float>(MotionTokens.Snappy, MotionLevel.MINIMAL)
        assertTrue(springFeedback is TweenSpec<*>)
        assertEquals(MINIMAL_FEEDBACK_DURATION_MS, (springFeedback as TweenSpec<*>).durationMillis)

        val tweenFeedback = motionTween<Float>(MotionTokens.TweenMedium, MotionLevel.MINIMAL)
        assertTrue(tweenFeedback is TweenSpec<*>)
        val duration = (tweenFeedback as TweenSpec<*>).durationMillis
        assertTrue(duration > 0)
        assertTrue(duration <= MINIMAL_FEEDBACK_DURATION_MS)
    }

    @Test
    fun everyMappingIsFinite() {
        MotionLevel.entries.forEach { level ->
            MotionIntent.entries.forEach { intent ->
                listOf(
                    motionSpring<Float>(MotionTokens.Snappy, level, intent),
                    motionTween<Float>(MotionTokens.TweenLong, level, intent),
                ).forEach { spec ->
                    assertTrue(
                        "$level/$intent produced an infinite spec",
                        spec is SnapSpec<*> || spec is TweenSpec<*> || spec is SpringSpec<*>,
                    )
                }
            }
        }
    }
}
