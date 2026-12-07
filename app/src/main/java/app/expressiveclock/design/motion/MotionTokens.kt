package app.expressiveclock.design.motion

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Spring parameters for the liquid-glass motion system.
 *
 * A parameter holder (rather than a typed [SpringSpec]) lets one token drive Float, Dp,
 * Color and Offset animations alike. Convert it with [asSpringSpec]. Keep all spring
 * values in this file so later screens never need ad-hoc specs.
 */
data class SpringToken(
    /** Resistance to motion; higher settles faster. */
    val stiffness: Float,
    /** 1f = critically damped (no overshoot); below 1f bounces; above 1f is sluggish. */
    val dampingRatio: Float,
) {
    /** The Compose spring spec for this token, for any animation value type [T]. */
    fun <T> asSpringSpec(): SpringSpec<T> = spring(
        stiffness = stiffness,
        dampingRatio = dampingRatio,
    )
}

/** Tween parameters for the liquid-glass motion system; convert with [asTweenSpec]. */
data class TweenToken(
    /** Total animation time in milliseconds; always finite, never infinite. */
    val durationMillis: Int,
    val easing: Easing,
) {
    /** The Compose tween spec for this token, for any animation value type [T]. */
    fun <T> asTweenSpec(delayMillis: Int = 0): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        delayMillis = delayMillis,
        easing = easing,
    )
}

/**
 * The motion vocabulary shared by every liquid-glass screen.
 *
 * Spring tokens trade stiffness against damping so response speed is ordered
 * Snappy > Smooth > Gentle:
 * - [Snappy] — 620 stiffness / 0.90 damping: fast, barely-bouncy tactile movement.
 *   Intended for dock indicator travel, toggle thumbs and press-release feedback.
 * - [Smooth] — 380 stiffness / 0.86 damping: medium, lightly expressive movement.
 *   Intended for screen and page transitions, list reflow and docked-card shifts.
 * - [Gentle] — 260 stiffness / 1.00 damping: slow, soft, no overshoot.
 *   Intended for sheets, dialogs and large surface expansions where bounciness
 *   would feel sloppy.
 *
 * Tween tokens are the fine-grained duration constants:
 * - [TweenShort] — 90 ms: micro-feedback (ripples, fades, colour changes).
 * - [TweenMedium] — 220 ms: content changes and crossfades.
 * - [TweenLong] — 420 ms: screen transitions and large surface entrances.
 *
 * All tokens are finite by construction; no infinite animations belong in this system.
 */
object MotionTokens {
    val Snappy = SpringToken(stiffness = 620f, dampingRatio = 0.90f)
    val Smooth = SpringToken(stiffness = 380f, dampingRatio = 0.86f)
    val Gentle = SpringToken(stiffness = 260f, dampingRatio = 1.00f)

    val TweenShort = TweenToken(durationMillis = 90, easing = FastOutSlowInEasing)
    val TweenMedium = TweenToken(durationMillis = 220, easing = FastOutSlowInEasing)
    val TweenLong = TweenToken(durationMillis = 420, easing = FastOutSlowInEasing)

    /**
     * Slow ambient drift for decorative backgrounds: 6 s per half-cycle, 12 s per full
     * oscillation. Deliberately far longer than [TweenLong]; this is atmosphere, not feedback.
     */
    val BackgroundDrift = TweenToken(durationMillis = 6000, easing = FastOutSlowInEasing)
}
