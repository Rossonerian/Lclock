package app.lclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import app.lclock.data.ClockStore
import app.lclock.data.DirectBootAlarmStore
import app.lclock.data.credentialStorageAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Reschedules all active alarms and timer notifications following device boot, exact-alarm
 * permission changes, or system clock changes.
 *
 * ## Android 15 (API 35+) Compliance
 *
 * This receiver handles `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`,
 * `MY_PACKAGE_REPLACED`, `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`, plus a process-registered
 * `USER_UNLOCKED` callback.
 *
 * When credential-protected storage is locked (`LOCKED_BOOT_COMPLETED` before first unlock),
 * schedules are restored from [DirectBootAlarmStore] in device-protected storage. Once unlocked,
 * [ClockStore] becomes authoritative and refreshes the Direct Boot mirror.
 *
 * To comply with Android 15 foreground service launch restrictions, this receiver contains **no
 * references or calls to `startForegroundService()`**.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val action = intent.action
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (app.credentialStorageAvailable()) {
                    reschedule(app, action)
                } else {
                    rescheduleDirectBoot(app, action)
                }
            } finally {
                pending.finish()
            }
        }
    }

    internal suspend fun reschedule(context: Context, reason: String? = null) = restorationMutex.withLock {
        val store = ClockStore(context)
        Notifications.ensureChannels(context)
        val lockedChanges = DirectBootAlarmStore.readLockedDirty(context)
        val alarms = if (lockedChanges != null) {
            store.updateAlarms { list -> DirectBootAlarmStore.reconcileLockedChanges(list, lockedChanges) }
        } else {
            store.alarmsNow()
        }
        DirectBootAlarmStore.mirrorIfUnlocked(context, alarms)
        AlarmScheduler.scheduleAll(context, alarms)
        val recovery = store.recoverAfterBoot()
        TimerScheduler.syncAll(context, recovery.timers)
        recovery.expiredTimers.forEach { timer ->
            Notifications.showMissed(
                context,
                Ringing(
                    id = timer.id,
                    isTimer = true,
                    label = timer.label,
                    startedAtMillis = timer.deadlineWallMillis,
                ),
            )
        }
        if (recovery.stopwatchChanged || recovery.stopwatch.running) {
            Notifications.showStopwatch(context, recovery.stopwatch)
        }
        Log.i(
            "ClockRestore",
            "Restored persisted schedules (reason=${reason ?: "unknown"}, timerChanged=${recovery.timerChanged}, stopwatchChanged=${recovery.stopwatchChanged}) after ${SystemClock.elapsedRealtime()}ms uptime",
        )
    }

    internal suspend fun rescheduleDirectBoot(context: Context, reason: String? = null) = restorationMutex.withLock {
        Notifications.ensureChannels(context)
        val alarms = DirectBootAlarmStore.read(context)
        AlarmScheduler.scheduleAll(context, alarms)
        Log.i(
            "ClockRestore",
            "Restored ${alarms.size} Direct Boot alarm schedules (reason=${reason ?: "unknown"}) after ${SystemClock.elapsedRealtime()}ms uptime",
        )
    }

    companion object {
        private val restorationMutex = Mutex()
    }
}
