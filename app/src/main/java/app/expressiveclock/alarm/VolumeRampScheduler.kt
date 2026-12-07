package app.expressiveclock.alarm

/** Where a ramp writes its level. The MediaPlayer wrapper scales this player only. */
internal interface VolumeSink {
    fun setVolume(volume: Float)
}

/** Minimal clock seam so the scheduling rules can be exercised without Android. */
internal interface RampTicker {
    fun schedule(delayMs: Long, action: () -> Unit): Any
    fun cancel(token: Any)
}

/**
 * Drives [VolumeRamp] through [RampTicker], with a generation guard so a late step from a stopped
 * or restarted ringer can never change the level of the current one.
 */
internal class VolumeRampScheduler(private val sink: VolumeSink, private val ticker: RampTicker) {
    private var generation = 0
    private val tokens = mutableListOf<Any>()

    /**
     * When [enabled] is false the target is written immediately and nothing is scheduled, which is
     * exactly the old instant-full-volume behaviour. Re-entry cancels the previous ramp first.
     */
    fun start(
        targetVolume: Float,
        enabled: Boolean,
        durationMs: Long = VolumeRamp.DEFAULT_DURATION_MS,
        stepCount: Int = VolumeRamp.DEFAULT_STEPS,
        startVolume: Float = VolumeRamp.startVolume(targetVolume),
    ) {
        cancelPending()
        val token = ++generation
        val target = targetVolume.coerceIn(0f, 1f)
        if (!enabled || target <= 0f || durationMs <= 0L || stepCount <= 0) {
            sink.setVolume(target)
            return
        }
        val from = startVolume.coerceIn(0f, target)
        sink.setVolume(from)
        for (step in VolumeRamp.steps(from, target, durationMs, stepCount).drop(1)) {
            tokens += ticker.schedule(step.atMs) {
                if (token == generation) sink.setVolume(step.volume)
            }
        }
    }

    /** Called when the player is released or paused; pending steps must never touch it again. */
    fun stop() {
        cancelPending()
        generation++
    }

    private fun cancelPending() {
        tokens.forEach { runCatching { ticker.cancel(it) } }
        tokens.clear()
    }
}
