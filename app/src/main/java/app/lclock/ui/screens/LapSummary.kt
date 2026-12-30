package app.lclock.ui.screens

import app.lclock.core.Lap
import app.lclock.core.stopwatchParts
import java.time.Duration

/** Visual highlight tag for a completed stopwatch lap. */
enum class LapTag(val label: String) {
    FASTEST("Fastest"),
    SLOWEST("Slowest"),
}

/** Fastest and slowest lap indices among completed laps, or null when no distinction applies. */
data class LapExtremes(
    val fastestIndex: Int?,
    val slowestIndex: Int?,
) {
    fun tagFor(lapIndex: Int): LapTag? = when (lapIndex) {
        fastestIndex -> LapTag.FASTEST
        slowestIndex -> LapTag.SLOWEST
        else -> null
    }
}

/**
 * Computes which completed laps are fastest and slowest.
 *
 * Marks neither when fewer than two completed laps exist, or when all completed laps have equal
 * split durations.
 */
fun computeLapExtremes(laps: List<Lap>): LapExtremes {
    if (laps.size < 2) return LapExtremes(fastestIndex = null, slowestIndex = null)
    val fastest = laps.minByOrNull { it.split } ?: return LapExtremes(null, null)
    val slowest = laps.maxByOrNull { it.split } ?: return LapExtremes(null, null)
    if (fastest.split == slowest.split) {
        return LapExtremes(fastestIndex = null, slowestIndex = null)
    }
    return LapExtremes(
        fastestIndex = fastest.index,
        slowestIndex = slowest.index,
    )
}

/**
 * Derives the elapsed duration of the active (in-progress) lap from [totalElapsed] and completed
 * [laps], clamping at [Duration.ZERO].
 */
fun currentLapElapsed(totalElapsed: Duration, laps: List<Lap>): Duration {
    val previousTotal = laps.maxOfOrNull { it.total } ?: Duration.ZERO
    val diff = totalElapsed.minus(previousTotal)
    return if (diff.isNegative) Duration.ZERO else diff
}

/** Formats a stopwatch duration as `MM:SS.CS` (or `HH:MM:SS` at or above 1 hour). */
fun formatStopwatchDuration(duration: Duration): String {
    val (p1, p2, p3) = duration.stopwatchParts()
    val separator = if (duration.toHours() > 0L) ":" else "."
    return "$p1:$p2$separator$p3"
}

/** Spoken summary of the stopwatch reading for accessibility without hundredths noise. */
fun formatStopwatchContentDescription(duration: Duration): String {
    val totalSeconds = (duration.toMillis().coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return buildString {
        append("Stopwatch, ")
        if (hours > 0L) {
            append("$hours hours ")
        }
        if (minutes > 0L || hours > 0L) {
            append("$minutes minutes ")
        }
        append("$seconds seconds")
    }
}
