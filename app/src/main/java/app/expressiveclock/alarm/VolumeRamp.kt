package app.expressiveclock.alarm

/** One volume change, measured from the moment playback starts. */
internal data class VolumeStep(val atMs: Long, val volume: Float)

/**
 * The shape of a gradual alarm: begin quietly, then rise in discrete steps to full relative
 * volume. Reimplemented from the common alarm-clock idea (start soft, reach the target at the end
 * of a fixed window); no third-party source code is included.
 *
 * Pure JVM code on purpose: the same curve is used by [VolumeRampScheduler] on device and by unit
 * tests with a fake clock. It never touches the system alarm stream volume or DND state.
 */
internal object VolumeRamp {
    /** Rise over eight seconds; a slow enough swell to wake without a sudden blast. */
    const val DEFAULT_DURATION_MS = 8_000L
    const val DEFAULT_STEPS = 16

    /** Start at an audible-but-gentle fraction of the target (12%). */
    const val START_FRACTION = 0.12f

    fun startVolume(targetVolume: Float, startFraction: Float = START_FRACTION): Float =
        targetVolume.coerceIn(0f, 1f) * startFraction.coerceIn(0f, 1f)

    /**
     * Volume at [elapsedMs]. Non-decreasing, never outside `[0, target]`, equal to [startVolume]
     * at t=0 and equal to [targetVolume] at and after [durationMs].
     */
    fun volumeAt(
        elapsedMs: Long,
        startVolume: Float,
        targetVolume: Float,
        durationMs: Long = DEFAULT_DURATION_MS,
        stepCount: Int = DEFAULT_STEPS,
    ): Float {
        val target = targetVolume.coerceIn(0f, 1f)
        val start = startVolume.coerceIn(0f, target)
        if (durationMs <= 0L || stepCount <= 0 || elapsedMs >= durationMs) return target
        val step = (elapsedMs.coerceAtLeast(0L) * stepCount / durationMs).toInt()
            .coerceIn(0, stepCount)
        return start + (target - start) * (step.toFloat() / stepCount)
    }

    /** The full schedule, including the t=0 starting level and the final target. */
    fun steps(
        startVolume: Float,
        targetVolume: Float,
        durationMs: Long = DEFAULT_DURATION_MS,
        stepCount: Int = DEFAULT_STEPS,
    ): List<VolumeStep> {
        val target = targetVolume.coerceIn(0f, 1f)
        val start = startVolume.coerceIn(0f, target)
        val count = stepCount.coerceAtLeast(1)
        if (durationMs <= 0L) return listOf(VolumeStep(0L, target))
        return (0..count).map { i ->
            val at = durationMs * i / count
            VolumeStep(at, volumeAt(at, start, target, durationMs, count))
        }
    }
}
