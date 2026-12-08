package app.lclock.design.motion

/**
 * How much motion the current environment should show.
 *
 * - [STANDARD] — full token motion, including decorative flourishes.
 * - [REDUCED] — faster, bounce-free movement for system "reduce animator duration".
 * - [MINIMAL] — decorative motion is removed (snap); state-change feedback is kept
 *   as a very short, non-zero transition so users can still see that an action
 *   took effect. MINIMAL is never "no feedback at all".
 */
enum class MotionLevel(val label: String) {
    STANDARD("Standard"),
    REDUCED("Reduced"),
    MINIMAL("Minimal"),
}

/**
 * Pure resolution of the effective [MotionLevel]. Never reads Android state; call
 * [SystemMotionScale.resolve] from a Context, or pass the scale in from a ViewModel.
 *
 * Rules:
 * - a non-null [userOverride] always wins, including when the system scale is 0;
 * - scale <= 0f (Android "animator duration scale" off, negatives treated defensively
 *   as off) yields [MotionLevel.MINIMAL];
 * - scale < 1f yields [MotionLevel.REDUCED];
 * - otherwise [MotionLevel.STANDARD].
 */
fun resolveMotionLevel(
    animatorDurationScale: Float,
    userOverride: MotionLevel? = null,
): MotionLevel = userOverride ?: when {
    animatorDurationScale <= 0f -> MotionLevel.MINIMAL
    animatorDurationScale < 1f -> MotionLevel.REDUCED
    else -> MotionLevel.STANDARD
}
