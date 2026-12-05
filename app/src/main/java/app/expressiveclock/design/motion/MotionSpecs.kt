package app.expressiveclock.design.motion

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.math.min

/** Why an animation is running; determines what survives [MotionLevel.MINIMAL]. */
enum class MotionIntent {
    /** Pure ornament (glow sweeps, idle drift, ambient pulsation); dropped under MINIMAL. */
    DECORATIVE,

    /** Feedback for a user or state change; kept as a short transition under MINIMAL. */
    STATE_CHANGE,
}

/** Reduced-motion springs are stiffer and fully damped, so they settle without bounce. */
private const val REDUCED_STIFFNESS_MULTIPLIER = 1.5f

/** The longest feedback transition allowed at [MotionLevel.MINIMAL]. */
const val MINIMAL_FEEDBACK_DURATION_MS = 90

/**
 * Maps a spring [token] to a Compose spec for [level].
 *
 * The return type is [AnimationSpec] rather than `SpringSpec<T>` on purpose: REDUCED
 * state feedback may be a tween and MINIMAL decorative motion must snap instantly,
 * neither of which is expressible as a spring spec. Compose has no `Spring<T>` type;
 * [SpringToken.asSpringSpec] is available when a caller specifically needs a spring.
 *
 * - STANDARD: the token unchanged.
 * - REDUCED: stiffer, critically damped spring (faster, no bounce).
 * - MINIMAL: [MotionIntent.DECORATIVE] snaps; [MotionIntent.STATE_CHANGE] keeps a
 *   short non-zero tween so the change is still perceivable.
 *
 * Defaults to [MotionIntent.STATE_CHANGE] so callers never silently lose feedback.
 */
fun <T> motionSpring(
    token: SpringToken,
    level: MotionLevel,
    intent: MotionIntent = MotionIntent.STATE_CHANGE,
): AnimationSpec<T> = when (level) {
    MotionLevel.STANDARD -> token.asSpringSpec()
    MotionLevel.REDUCED -> spring(
        stiffness = token.stiffness * REDUCED_STIFFNESS_MULTIPLIER,
        dampingRatio = 1f,
    )
    MotionLevel.MINIMAL -> when (intent) {
        MotionIntent.DECORATIVE -> snap()
        MotionIntent.STATE_CHANGE -> tween(
            durationMillis = MINIMAL_FEEDBACK_DURATION_MS,
            easing = FastOutSlowInEasing,
        )
    }
}

/**
 * Maps a tween [token] to a Compose spec for [level].
 *
 * - STANDARD: the token unchanged.
 * - REDUCED: half the duration, same easing.
 * - MINIMAL: [MotionIntent.DECORATIVE] snaps; [MotionIntent.STATE_CHANGE] keeps a
 *   short non-zero tween (at most [MINIMAL_FEEDBACK_DURATION_MS]).
 *
 * Every returned spec is finite; there are no infinite animations in this system.
 */
fun <T> motionTween(
    token: TweenToken,
    level: MotionLevel,
    intent: MotionIntent = MotionIntent.STATE_CHANGE,
): AnimationSpec<T> = when (level) {
    MotionLevel.STANDARD -> token.asTweenSpec()
    MotionLevel.REDUCED -> tween(
        durationMillis = (token.durationMillis / 2).coerceAtLeast(1),
        easing = token.easing,
    )
    MotionLevel.MINIMAL -> when (intent) {
        MotionIntent.DECORATIVE -> snap()
        MotionIntent.STATE_CHANGE -> tween(
            durationMillis = min(token.durationMillis, MINIMAL_FEEDBACK_DURATION_MS).coerceAtLeast(1),
            easing = token.easing,
        )
    }
}
