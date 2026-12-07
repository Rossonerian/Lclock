package app.expressiveclock.data

import android.content.Context
import android.provider.Settings

/**
 * Injectable boot-count source so reboot-recovery logic can be tested without Android globals.
 */
fun interface BootCountProvider {
    fun currentBootCount(): Int
}

/**
 * Reads the device's monotonic boot counter (`Settings.Global.BOOT_COUNT`).
 *
 * Timers and stopwatches use `elapsedRealtime()` during a single boot so wall-clock and DST changes
 * never shift them; comparing against [currentBootCount] distinguishes a process restart on the
 * same boot from an actual device reboot where `elapsedRealtime()` resets to zero.
 */
object BootIdentity {
    fun currentBootCount(context: Context): Int = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            .coerceAtLeast(0)
    }.getOrDefault(0)

    fun provider(context: Context): BootCountProvider = BootCountProvider {
        currentBootCount(context)
    }
}
