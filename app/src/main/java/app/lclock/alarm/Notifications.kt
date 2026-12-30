package app.lclock.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import app.lclock.MainActivity
import app.lclock.R
import app.lclock.core.ClockTimer
import app.lclock.core.Stopwatch
import app.lclock.core.TimerState
import app.lclock.core.clockFormat
import java.util.Date

/**
 * Every channel and every notification the app posts.
 *
 * ## The timer and stopwatch notifications carry no service
 *
 * They do not need one. A countdown is a *deadline*, not a process: the remaining time is
 * `deadline − elapsedRealtime()`, correct whether or not this app has run since. So the ongoing
 * notification is posted once with `setUsesChronometer` and the system renders the ticking digits
 * itself, at zero cost to the app, for as long as the notification exists. Notifications outlive
 * the process that posted them. A foreground service would burn a wakelock to recompute a number
 * the platform can derive from a timestamp.
 *
 * `setChronometerCountDown(true)` is what makes the timer count *down* rather than up; it needs
 * API 24 and the app's floor is 26. The expiry itself is an exact alarm, so nothing has to be
 * awake to notice it.
 *
 * The ringer is the one thing that does take a foreground service, because looping audio is real
 * ongoing work (see [AlarmService]).
 */
object Notifications {

    const val CHANNEL_ALARM = "alarm"
    const val CHANNEL_TIMER = "timer"
    const val CHANNEL_STOPWATCH = "stopwatch"
    const val CHANNEL_NOTICE = "alarm_notice"

    const val ID_RINGING = 1
    const val ID_TIMER = 2
    const val ID_STOPWATCH = 3

    private const val TAG_ALARM_NOTICE = "alarm-notice"
    private const val TAG_TIMER_NOTICE = "timer-notice"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService<NotificationManager>() ?: return

        // No sound on the channel: the ringer plays its own looping audio, and a channel sound
        // would fire a second, one-shot copy over the top of it.
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALARM, "Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "A ringing alarm"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TIMER, "Timers", NotificationManager.IMPORTANCE_LOW).apply {
                description = "A running timer"
                setSound(null, null)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_STOPWATCH, "Stopwatch", NotificationManager.IMPORTANCE_LOW).apply {
                description = "A running stopwatch"
                setSound(null, null)
            }
        )
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val alarmAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_NOTICE, "Missed alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Missed alarms and fallback alerts"
                setSound(alarmSound, alarmAudio)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
        )
    }

    /* ── Timer ──────────────────────────────────────────────────────────────────────────────── */

    fun showTimer(context: Context, timer: ClockTimer) {
        showTimers(context, listOf(timer))
    }

    fun showTimers(context: Context, timers: List<ClockTimer>) {
        val active = timers.filter { it.state == TimerState.RUNNING || it.state == TimerState.PAUSED }
        if (active.isEmpty()) {
            hideTimer(context)
            return
        }
        val nowElapsed = SystemClock.elapsedRealtime()
        val runningTimers = active.filter { it.state == TimerState.RUNNING }
        val primary = runningTimers.minByOrNull { it.remaining(nowElapsed).toMillis() } ?: active.first()
        val running = primary.state == TimerState.RUNNING
        val extraCount = active.size - 1
        val title = buildString {
            append(primary.label.ifBlank { "Timer" })
            if (extraCount > 0) append(" · +$extraCount more")
        }

        val b = NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(context, TAB_TIMERS))
            .addAction(
                0,
                if (running) "Pause" else "Resume",
                broadcast(context, ClockActionReceiver.ACTION_TIMER_TOGGLE, 20, primary.id),
            )
            .addAction(0, "+1 min", broadcast(context, ClockActionReceiver.ACTION_TIMER_ADD, 21, primary.id))
            .addAction(0, "Cancel", broadcast(context, ClockActionReceiver.ACTION_TIMER_CANCEL, 22, primary.id))

        if (running) {
            b.setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + primary.remaining(nowElapsed).toMillis())
                .setShowWhen(true)
        } else {
            b.setUsesChronometer(false)
                .setShowWhen(false)
                .setContentText("Paused · ${primary.pausedRemaining.clockFormat()}")
        }
        post(context, ID_TIMER, b.build())
    }

    fun hideTimer(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_TIMER)
    }

    /* ── Stopwatch ──────────────────────────────────────────────────────────────────────────── */

    fun showStopwatch(context: Context, sw: Stopwatch) {
        val b = NotificationCompat.Builder(context, CHANNEL_STOPWATCH)
            .setSmallIcon(R.drawable.ic_stat_stopwatch)
            .setContentTitle("Stopwatch")
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(context, TAB_STOPWATCH))
            .addAction(
                0,
                if (sw.running) "Stop" else "Start",
                broadcast(context, ClockActionReceiver.ACTION_SW_TOGGLE, 30),
            )
            .addAction(
                0,
                if (sw.running) "Lap" else "Reset",
                broadcast(
                    context,
                    if (sw.running) ClockActionReceiver.ACTION_SW_LAP else ClockActionReceiver.ACTION_SW_RESET,
                    31,
                ),
            )

        if (sw.running) {
            // Counting up: `when` is the instant it started, which the platform subtracts from now.
            b.setUsesChronometer(true)
                .setWhen(System.currentTimeMillis() - sw.elapsed(SystemClock.elapsedRealtime()).toMillis())
                .setShowWhen(true)
        } else {
            b.setUsesChronometer(false)
                .setShowWhen(false)
                .setContentText(sw.accumulated.clockFormat(withHours = true))
        }
        post(context, ID_STOPWATCH, b.build())
    }

    fun hideStopwatch(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_STOPWATCH)
    }

    /* ── Notices ────────────────────────────────────────────────────────────────────────────── */

    internal fun showMissed(context: Context, ringing: Ringing) {
        ensureChannels(context)
        val title = if (ringing.isTimer) "Timer finished" else "Missed alarm"
        val timeText = DateFormat.getTimeFormat(context).format(Date(ringing.startedAtMillis))
        val text = if (ringing.label.isNotBlank()) "${ringing.label} · $timeText" else timeText
        val tab = if (ringing.isTimer) TAB_TIMERS else TAB_ALARMS
        val icon = if (ringing.isTimer) R.drawable.ic_stat_timer else R.drawable.ic_stat_alarm
        val b = NotificationCompat.Builder(context, CHANNEL_NOTICE)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(text)
            .setSilent(true)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(context, tab))
        post(context, ringing.id.toInt(), b.build(), tag = noticeTag(ringing.isTimer))
    }

    fun showCouldNotRing(context: Context, id: Long, label: String, isTimer: Boolean) {
        ensureChannels(context)
        val title = label.ifBlank { if (isTimer) "Timer" else "Alarm" }
        val tab = if (isTimer) TAB_TIMERS else TAB_ALARMS
        val icon = if (isTimer) R.drawable.ic_stat_timer else R.drawable.ic_stat_alarm
        val b = NotificationCompat.Builder(context, CHANNEL_NOTICE)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText("Android blocked the full alarm. Tap to open.")
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(context, tab))
        if (!isTimer) {
            b.addAction(
                0,
                "Snooze",
                broadcast(context, ClockActionReceiver.ACTION_SNOOZE, 13_000 + id.toInt(), id),
            )
        }
        post(context, id.toInt(), b.build(), tag = noticeTag(isTimer))
    }

    /** False when the user turned off the app's notifications or its "Alarms" category. */
    fun canShowRinging(context: Context): Boolean {
        val nm = NotificationManagerCompat.from(context)
        val channel = nm.getNotificationChannelCompat(CHANNEL_ALARM)
        return nm.areNotificationsEnabled() && channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun hideNotice(context: Context, id: Long) {
        NotificationManagerCompat.from(context).cancel(TAG_ALARM_NOTICE, id.toInt())
    }

    private fun noticeTag(isTimer: Boolean): String =
        if (isTimer) TAG_TIMER_NOTICE else TAG_ALARM_NOTICE

    /* ── Plumbing ───────────────────────────────────────────────────────────────────────────── */

    const val TAB_ALARMS = "alarms"
    const val TAB_TIMERS = "timers"
    const val TAB_STOPWATCH = "stopwatch"
    const val EXTRA_TAB = "tab"

    fun openApp(context: Context, tab: String): PendingIntent = PendingIntent.getActivity(
        context,
        tab.hashCode(),
        Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_TAB, tab),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun broadcast(context: Context, action: String, requestCode: Int, id: Long = 0L): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, ClockActionReceiver::class.java).setAction(action)
                .putExtra(AlarmReceiver.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /**
     * Posts, unless the user said no.
     *
     * `POST_NOTIFICATIONS` is a runtime permission from API 33 and every one of these calls sits
     * on a path that must not throw, whether a receiver, a service or a coroutine with no UI.
     * Checking here once is cheaper than a try/catch at every call site and it fails the way it
     * should: the alarm still rings, it is just not announced.
     */
    private fun post(context: Context, id: Int, n: android.app.Notification, tag: String? = null) {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        try {
            if (tag != null) nm.notify(tag, id, n) else nm.notify(id, n)
        }
        catch (_: SecurityException) { /* Permission may be revoked between check and post. */ }
        catch (error: RuntimeException) { android.util.Log.w("ClockNotification", "Unable to post notification", error) }
    }
}
