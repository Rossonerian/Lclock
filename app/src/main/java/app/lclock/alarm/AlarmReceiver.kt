package app.lclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import app.lclock.core.Alarm
import app.lclock.core.TimerState
import app.lclock.core.canDeliverDateOccurrence
import app.lclock.data.ClockStore
import app.lclock.data.DirectBootAlarmStore
import app.lclock.data.credentialStorageAvailable
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal data class AlarmFireResult(
    val updatedAlarms: List<Alarm>,
    val firingAlarm: Alarm? = null,
    val expiredDate: Boolean = false,
)

/**
 * Pure alarm-fire state transition shared between unlocked [ClockStore] and locked
 * [DirectBootAlarmStore] paths. Idempotent for repeated [at] deliveries.
 */
internal fun applyAlarmFire(
    list: List<Alarm>,
    id: Long,
    at: Long,
    now: ZonedDateTime = ZonedDateTime.now(),
): AlarmFireResult {
    var firing: Alarm? = null
    var expiredDate = false
    val updated = list.map { alarm ->
        if (alarm.id != id || !alarm.enabled || (at > 0 && !UpcomingAlarm.matches(alarm, at, now.zone))) {
            alarm
        } else if (!alarm.canDeliverDateOccurrence(at, now)) {
            expiredDate = true
            alarm.copy(
                enabled = false,
                snoozedUntilMillis = null,
                skippedOccurrenceMillis = at.takeIf { it > 0 },
                skippedOccurrenceDate = alarm.specificDate,
            )
        } else {
            firing = alarm
            alarm.copy(
                enabled = !alarm.isOneShot,
                snoozedUntilMillis = null,
                skippedOccurrenceMillis = at.takeIf { it > 0 } ?: alarm.skippedOccurrenceMillis,
                skippedOccurrenceDate = if (alarm.snoozedUntilMillis == at) {
                    alarm.skippedOccurrenceDate
                } else if (at > 0) {
                    Instant.ofEpochMilli(at).atZone(now.zone).toLocalDate()
                } else {
                    now.toLocalDate()
                },
            )
        }
    }
    return AlarmFireResult(updatedAlarms = updated, firingAlarm = firing, expiredDate = expiredDate)
}

/**
 * Handles exact alarm firings and timer expiries from `AlarmManager`.
 *
 * ## `goAsync`
 *
 * Reading DataStore suspends and `onReceive` runs on the main thread with a hard deadline. The
 * pending result keeps the process alive across the coroutine; `finish()` must be reached on every
 * path or the receiver leaks and the system eventually kills the app for it.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    ACTION_FIRE -> fire(app, intent.getLongExtra(EXTRA_ID, -1L), intent.getLongExtra(UpcomingAlarm.AT, 0))
                    UpcomingAlarm.SHOW, UpcomingAlarm.SKIP -> UpcomingAlarm.receive(app, intent)
                    ACTION_TIMER_EXPIRED -> timerExpired(app, intent.getLongExtra(EXTRA_ID, -1L))
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun fire(context: Context, id: Long, at: Long) {
        if (at > System.currentTimeMillis() + 1000) return
        var outcome: AlarmFireResult? = null
        val cleared = if (context.credentialStorageAvailable()) {
            ClockStore(context).updateAlarms { list ->
                applyAlarmFire(list, id, at).also { outcome = it }.updatedAlarms
            }
        } else {
            DirectBootAlarmStore.update(context) { list ->
                applyAlarmFire(list, id, at).also { outcome = it }.updatedAlarms
            }
        }
        val result = outcome ?: return
        if (result.expiredDate) {
            AlarmScheduler.cancel(context, id)
            return
        }
        val alarm = result.firingAlarm ?: return
        UpcomingAlarm.hide(context, id)
        cleared.firstOrNull { it.id == id }?.let { AlarmScheduler.schedule(context, it) }

        startRinger(
            context = context,
            intent = Intent(context, AlarmService::class.java)
                .setAction(AlarmService.ACTION_START)
                .putExtra(EXTRA_ID, alarm.id)
                .putExtra(UpcomingAlarm.AT, at),
            id = alarm.id,
            label = alarm.label,
            isTimer = false,
        )
    }

    private suspend fun timerExpired(context: Context, timerId: Long) {
        if (!context.credentialStorageAvailable()) return
        val store = ClockStore(context)
        val nowElapsed = SystemClock.elapsedRealtime()
        var expiredTarget: app.lclock.core.ClockTimer? = null
        val updated = store.updateTimers { list ->
            val target = if (timerId > 0L) {
                list.firstOrNull { it.id == timerId }
            } else {
                list.firstOrNull { it.state == TimerState.RUNNING && it.remaining(nowElapsed).toMillis() <= 1000L }
            }
            if (target == null || target.state != TimerState.RUNNING ||
                target.remaining(nowElapsed).toMillis() > 1000L
            ) {
                list
            } else {
                expiredTarget = target.copy(state = TimerState.FINISHED, pausedRemaining = java.time.Duration.ZERO)
                list.map { if (it.id == target.id) expiredTarget!! else it }
            }
        }
        val finished = expiredTarget ?: return
        TimerScheduler.syncAll(context, updated)
        startRinger(
            context = context,
            intent = Intent(context, AlarmService::class.java)
                .setAction(AlarmService.ACTION_START_TIMER)
                .putExtra(EXTRA_ID, finished.id),
            id = finished.id,
            label = finished.label,
            isTimer = true,
        )
    }

    private fun startRinger(
        context: Context,
        intent: Intent,
        id: Long,
        label: String,
        isTimer: Boolean,
    ) {
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Foreground ringer start blocked for id=$id isTimer=$isTimer", error)
            Notifications.ensureChannels(context)
            Notifications.showCouldNotRing(context, id, label, isTimer)
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        const val ACTION_FIRE = "app.lclock.FIRE"
        const val ACTION_TIMER_EXPIRED = "app.lclock.TIMER_EXPIRED"
        const val EXTRA_ID = "id"
    }
}
