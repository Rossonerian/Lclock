package app.expressiveclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import app.expressiveclock.core.withAddedSeconds
import app.expressiveclock.core.Alarm
import app.expressiveclock.core.Lap
import app.expressiveclock.core.Stopwatch
import app.expressiveclock.core.TimerState
import app.expressiveclock.data.AlarmSettings
import app.expressiveclock.data.BootIdentity
import app.expressiveclock.data.ClockStore
import app.expressiveclock.data.DirectBootAlarmStore
import app.expressiveclock.data.credentialStorageAvailable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration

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
                    ACTION_TIMER_TOGGLE -> if (app.credentialStorageAvailable()) timerToggle(app, ClockStore(app))
                    ACTION_TIMER_ADD -> if (app.credentialStorageAvailable()) timerAdd(app, ClockStore(app))
                    ACTION_TIMER_CANCEL -> {
                        AlarmService.stop(app)
                        if (app.credentialStorageAvailable()) {
                            ClockStore(app).putTimer(null)
                            TimerScheduler.sync(app, null)
                        }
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

    private suspend fun timerToggle(context: Context, store: ClockStore) {
        val t = store.timerNow() ?: return
        val now = SystemClock.elapsedRealtime()
        val boot = BootIdentity.currentBootCount(context)
        val next = when (t.state) {
            TimerState.RUNNING -> t.pausedAt(now, boot)
            else -> t.resumedAt(now, System.currentTimeMillis(), boot)
        }
        store.putTimer(next)
        TimerScheduler.sync(context, next)
    }

    private suspend fun timerAdd(context: Context, store: ClockStore) {
        val t = store.timerNow() ?: return
        val next = t.withAddedSeconds(60)
        store.putTimer(next)
        TimerScheduler.sync(context, next)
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
        const val ACTION_SNOOZE = "app.expressiveclock.SNOOZE"
        const val ACTION_DISMISS = "app.expressiveclock.DISMISS"
        const val ACTION_TIMER_TOGGLE = "app.expressiveclock.TIMER_TOGGLE"
        const val ACTION_TIMER_ADD = "app.expressiveclock.TIMER_ADD"
        const val ACTION_TIMER_CANCEL = "app.expressiveclock.TIMER_CANCEL"
        const val ACTION_SW_TOGGLE = "app.expressiveclock.SW_TOGGLE"
        const val ACTION_SW_LAP = "app.expressiveclock.SW_LAP"
        const val ACTION_SW_RESET = "app.expressiveclock.SW_RESET"
    }
}
