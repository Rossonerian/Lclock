package app.expressiveclock.design.motion

/**
 * Pure snapshot of the motion environment resolved at the composition root and provided through
 * [LocalMotionLevel]. No Android types: the caller reads the system scale with
 * [SystemMotionScale.read] and passes it here, so the root's decision is JVM-testable.
 *
 * @param level the level provided to every descendant via [LocalMotionLevel].
 * @param animateBackgroundDrift whether decorative background drift may run at all.
 */
data class MotionEnvironment(
    val level: MotionLevel,
    val animateBackgroundDrift: Boolean,
)

/**
 * Wiring seam used by the composition root: turn a system animator-duration scale (plus an
 * optional user override) into the provided motion environment. The override is left `null` at
 * the root today because no in-app motion preference exists yet; the parameter keeps the seam
 * ready for one without touching the pure [resolveMotionLevel] rule.
 *
 * Animator-scale 0 resolves to [MotionLevel.MINIMAL], which stops the decorative drift loop.
 */
fun resolveMotionEnvironment(
    animatorDurationScale: Float,
    userOverride: MotionLevel? = null,
): MotionEnvironment {
    val level = resolveMotionLevel(animatorDurationScale, userOverride)
    return MotionEnvironment(level, animateBackgroundDrift(level))
}

/**
 * Decorative background drift is atmosphere, not feedback: it runs only at [MotionLevel.STANDARD].
 * REDUCED and MINIMAL are static. This is deliberately separate from [motionTween]'s REDUCED
 * "half the duration" mapping, which would make a slow loop faster rather than calmer and is
 * still correct for state-change feedback elsewhere.
 */
fun animateBackgroundDrift(level: MotionLevel): Boolean = level == MotionLevel.STANDARD
