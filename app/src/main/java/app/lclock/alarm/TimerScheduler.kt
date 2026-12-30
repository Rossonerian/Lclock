package app.lclock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.getSystemService
import app.lclock.core.ClockTimer
import app.lclock.core.TimerState

internal fun ClockTimer.isActiveForNotification(): Boolean =
    state == TimerState.RUNNING || (state == TimerState.PAUSED && pausedRemaining != total)

/**
 * Keeps every concurrent timer's expiry alarm and the ongoing timer notification in step with
 * the persisted timer list.
 *
 * Each running timer gets its own stable [PendingIntent] (`requestCode = TIMER_REQUEST_BASE + id`)
 * so concurrent timers expire independently and cancelled/removed timers are always cleaned up.
 */
object TimerScheduler {

    private const val PREFS = "timer_scheduler_ids"
    private const val KEY_ARMED_IDS = "armed_ids"
    private const val TIMER_REQUEST_BASE = 10_000

    fun requestCodeFor(id: Long): Int = TIMER_REQUEST_BASE + (id.toInt() and 0x7FFF)

    fun sync(context: Context, timer: ClockTimer?) {
        syncAll(context, listOfNotNull(timer))
    }

    fun syncAll(context: Context, timers: List<ClockTimer>) {
        val am = context.getSystemService<AlarmManager>() ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previouslyArmed = prefs.getStringSet(KEY_ARMED_IDS, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            .orEmpty()

        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val running = timers.filter { it.state == TimerState.RUNNING && it.deadlineElapsedMillis > nowElapsed }
        val runningIds = running.map { it.id }.toSet()

        // Cancel any previously armed timer that is no longer running (paused, finished, or deleted),
        // as well as legacy single-timer request code 900.
        am.cancel(legacyExpiryIntent(context))
        previouslyArmed.filterNot { it in runningIds }.forEach { staleId ->
            am.cancel(expiryIntent(context, staleId))
        }

        val show = Notifications.openApp(context, Notifications.TAB_TIMERS)
        running.forEach { timer ->
            val pi = expiryIntent(context, timer.id)
            am.cancel(pi)
            val inMillis = timer.deadlineElapsedMillis - nowElapsed
            am.setAlarmClock(
                AlarmManager.AlarmClockInfo(nowWall + inMillis, show),
                pi,
            )
        }

        prefs.edit().putStringSet(KEY_ARMED_IDS, runningIds.map { it.toString() }.toSet()).apply()

        val active = timers.filter { it.isActiveForNotification() }
        if (active.isEmpty()) {
            Notifications.hideTimer(context)
        } else {
            Notifications.showTimers(context, active)
        }
    }

    private fun expiryIntent(context: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCodeFor(id),
        Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_TIMER_EXPIRED)
            .putExtra(AlarmReceiver.EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun legacyExpiryIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        900,
        Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_TIMER_EXPIRED),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
