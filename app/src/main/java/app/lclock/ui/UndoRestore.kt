package app.lclock.ui

import app.lclock.core.Alarm
import app.lclock.core.canEnable
import java.time.ZonedDateTime

/**
 * Inserts [item] back into `this` list at [index] (clamped to `0..size`) unless an element
 * with the same key ([keyOf]) is already present.
 */
fun <T, K> List<T>.restoreAt(
    item: T,
    index: Int,
    keyOf: (T) -> K,
): List<T> {
    val key = keyOf(item)
    if (any { keyOf(it) == key }) return this
    val targetIndex = index.coerceIn(0, size)
    return toMutableList().apply { add(targetIndex, item) }
}

/**
 * Returns this alarm ready for undo restoration at [now]: if it is an enabled alarm with a
 * specific one-time date that has already passed, it is restored switched off.
 */
fun Alarm.restoredFor(now: ZonedDateTime): Alarm =
    if (enabled && hasSpecificDate && !canEnable(now)) copy(enabled = false) else this
