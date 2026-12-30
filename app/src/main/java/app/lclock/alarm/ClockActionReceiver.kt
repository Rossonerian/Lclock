package app.lclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import app.lclock.core.withAddedSeconds
import app.lclock.core.Alarm
import app.lclock.core.ClockTimer
import app.lclock.core.Lap
import app.lclock.core.Stopwatch
import app.lclock.core.TimerState
import app.lclock.data.AlarmSettings
import app.lclock.data.BootIdentity
import app.lclock.data.ClockStore
import app.lclock.data.DirectBootAlarmStore
import app.lclock.data.credentialStorageAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration

internal fun List<ClockTimer>.withoutTimer(id: Long): List<ClockTimer> =
    if (id <= 0L) this else filterNot { it.id == id }

/**
 * The buttons on the notifications, and nothing else.
 *
 * Every one of these does exactly what the equivalent button in the app does, by writing the same
 * store, which is the reason the app needs no code to hear about it. `ClockStore` exposes flows,
 * the view model collects them, so pausing a timer from the shade updates the running screen
 * behind it with no broadcast, no binder and no event bus.
 */
class ClockActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val id = intent.getLongExtra(AlarmReceiver.EXTRA_ID, -1L)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    ACTION_SNOOZE -> snooze(app, id)
                    ACTION_DISMISS -> AlarmService.stop(app)
                    ACTION_TIMER_TOGGLE -> if (app.credentialStorageAvailable()) timerToggle(app, ClockStore(app), id)
                    ACTION_TIMER_ADD -> if (app.credentialStorageAvailable()) timerAdd(app, ClockStore(app), id)
                    ACTION_TIMER_CANCEL -> {
                        if (app.credentialStorageAvailable()) {
                            val store = ClockStore(app)
                            val updated = store.updateTimers { list -> list.withoutTimer(id) }
                            TimerScheduler.syncAll(app, updated)
                        }
                        // After the save, so a chime that is still loading finds no finished timer.
                        AlarmService.stopTimer(app, id)
                    }
                    ACTION_SW_TOGGLE -> if (app.credentialStorageAvailable()) stopwatchToggle(app, ClockStore(app))
                    ACTION_SW_LAP -> if (app.credentialStorageAvailable()) stopwatchLap(app, ClockStore(app))
                    ACTION_SW_RESET -> {
                        if (app.credentialStorageAvailable()) {
                            ClockStore(app).putStopwatch(Stopwatch(bootCount = BootIdentity.currentBootCount(app)))
                            Notifications.hideStopwatch(app)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun snooze(context: Context, id: Long) {
        AlarmService.stop(context)
        Notifications.hideNotice(context, id)
        val unlocked = context.credentialStorageAvailable()
        val minutes = if (unlocked) {
            ClockStore(context).settingsNow().alarms.snoozeMinutes
        } else {
            AlarmSettings().snoozeMinutes
        }
        val due = System.currentTimeMillis() + minutes * 60_000L
        val transform: (List<Alarm>) -> List<Alarm> = { list ->
            list.map {
                // Re-arming matters for a one-shot: firing disabled it, and a snooze has to bring it
                // back or the second ring never happens.
                if (it.id == id) it.copy(snoozedUntilMillis = due, enabled = true) else it
            }
        }
        val updated = if (unlocked) {
            ClockStore(context).updateAlarms(transform)
        } else {
            DirectBootAlarmStore.update(context, transform)
        }
        updated.firstOrNull { it.id == id }?.let { AlarmScheduler.schedule(context, it) }
    }

    private suspend fun timerToggle(context: Context, store: ClockStore, id: Long) {
        val now = SystemClock.elapsedRealtime()
        val boot = BootIdentity.currentBootCount(context)
        val updated = store.updateTimers { list ->
            val targetId = if (id > 0L) id else list.firstOrNull()?.id
            list.map { t ->
                if (t.id != targetId) t
                else when (t.state) {
                    TimerState.RUNNING -> t.pausedAt(now, boot)
                    else -> t.resumedAt(now, System.currentTimeMillis(), boot)
                }
            }
        }
        TimerScheduler.syncAll(context, updated)
    }

    private suspend fun timerAdd(context: Context, store: ClockStore, id: Long) {
        val updated = store.updateTimers { list ->
            val targetId = if (id > 0L) id else list.firstOrNull()?.id
            list.map { t -> if (t.id == targetId) t.withAddedSeconds(60) else t }
        }
        TimerScheduler.syncAll(context, updated)
    }

    private suspend fun stopwatchToggle(context: Context, store: ClockStore) {
        val sw = store.stopwatch.first()
        val next = sw.toggledAt(SystemClock.elapsedRealtime(), BootIdentity.currentBootCount(context))
        store.putStopwatch(next)
        Notifications.showStopwatch(context, next)
    }

    private suspend fun stopwatchLap(context: Context, store: ClockStore) {
        val sw = store.stopwatch.first()
        if (!sw.running) return
        val total = sw.elapsed(SystemClock.elapsedRealtime())
        val previous = sw.laps.firstOrNull()?.total ?: Duration.ZERO
        val next = sw.copy(laps = listOf(Lap(sw.laps.size + 1, total.minus(previous), total)) + sw.laps)
        store.putStopwatch(next)
        Notifications.showStopwatch(context, next)
    }

    companion object {
        const val ACTION_SNOOZE = "app.lclock.SNOOZE"
        const val ACTION_DISMISS = "app.lclock.DISMISS"
        const val ACTION_TIMER_TOGGLE = "app.lclock.TIMER_TOGGLE"
        const val ACTION_TIMER_ADD = "app.lclock.TIMER_ADD"
        const val ACTION_TIMER_CANCEL = "app.lclock.TIMER_CANCEL"
        const val ACTION_SW_TOGGLE = "app.lclock.SW_TOGGLE"
        const val ACTION_SW_LAP = "app.lclock.SW_LAP"
        const val ACTION_SW_RESET = "app.lclock.SW_RESET"
    }
}
