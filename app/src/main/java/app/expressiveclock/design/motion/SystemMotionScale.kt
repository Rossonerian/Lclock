package app.expressiveclock.design.motion

import android.content.Context
import android.provider.Settings

/**
 * Thin Android wrapper around the system animator-duration scale. All decision
 * logic lives in the pure [resolveMotionLevel] resolver and is JVM-testable.
 *
 * Intended use: read once at the composition root and provide the result through
 * [LocalMotionLevel]; do not call Settings on every recomposition.
 */
object SystemMotionScale {
    /**
     * Current `Settings.Global.ANIMATOR_DURATION_SCALE`, defaulting to 1f when unset.
     * Negative values are clamped to 0f, which resolves to [MotionLevel.MINIMAL].
     */
    fun read(context: Context): Float =
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ).coerceAtLeast(0f)

    /** Resolves the effective level for this context, with an optional user override. */
    fun resolve(context: Context, userOverride: MotionLevel? = null): MotionLevel =
        resolveMotionLevel(read(context), userOverride)
}
