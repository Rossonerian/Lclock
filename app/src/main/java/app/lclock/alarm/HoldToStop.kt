package app.lclock.alarm

internal const val HOLD_TO_STOP_DURATION_MS = 1200L

/**
 * Pure state for the hold-to-stop interaction.
 * Driven from real elapsed time so it works even when system animations are disabled.
 */
internal data class HoldToStopState(
    val isHolding: Boolean = false,
    val startTimeMs: Long? = null,
    val elapsedMs: Long = 0L,
    val durationMs: Long = HOLD_TO_STOP_DURATION_MS,
) {
    val progress: Float
        get() = holdProgress(elapsedMs, durationMs)

    val isDone: Boolean
        get() = isHoldDone(elapsedMs, durationMs)

    fun start(nowMs: Long): HoldToStopState = HoldToStopState(
        isHolding = true,
        startTimeMs = nowMs,
        elapsedMs = 0L,
        durationMs = durationMs,
    )

    fun advance(nowMs: Long): HoldToStopState {
        if (!isHolding || startTimeMs == null) return this
        val nextElapsed = (nowMs - startTimeMs).coerceAtLeast(0L)
        return copy(elapsedMs = nextElapsed)
    }

    fun reset(): HoldToStopState = HoldToStopState(
        isHolding = false,
        startTimeMs = null,
        elapsedMs = 0L,
        durationMs = durationMs,
    )
}

internal fun holdProgress(
    elapsedMs: Long,
    durationMs: Long = HOLD_TO_STOP_DURATION_MS,
): Float {
    if (durationMs <= 0L) return if (elapsedMs >= 0L) 1f else 0f
    if (elapsedMs <= 0L) return 0f
    return (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

internal fun isHoldDone(
    elapsedMs: Long,
    durationMs: Long = HOLD_TO_STOP_DURATION_MS,
): Boolean = elapsedMs >= durationMs
