package app.expressiveclock.design.motion

import androidx.compose.runtime.compositionLocalOf

/**
 * The [MotionLevel] for this subtree. Providers should pass the result of
 * [SystemMotionScale.resolve] (or a user preference); consumers pass it to
 * [motionSpring] / [motionTween] instead of writing their own animation specs.
 *
 * Defaults to [MotionLevel.STANDARD] so previews and plain Compose content are unchanged.
 */
val LocalMotionLevel = compositionLocalOf { MotionLevel.STANDARD }
