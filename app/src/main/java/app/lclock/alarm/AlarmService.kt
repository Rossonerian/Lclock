package app.lclock.alarm

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import app.lclock.R
import app.lclock.data.AlarmSettings
import app.lclock.data.ClockStore
import app.lclock.data.DirectBootAlarmStore
import app.lclock.data.SILENT
import app.lclock.data.credentialStorageAvailable
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class Ringing(
    val id: Long,
    val isTimer: Boolean,
    val label: String,
    val startedAtMillis: Long,
)

internal fun missedByReplacement(current: Ringing?, next: Ringing): Ringing? =
    current?.takeIf { it.id != next.id || it.isTimer != next.isTimer }

internal fun timerActionStopsRinger(ringing: Ringing?, timerId: Long?): Boolean {
    if (ringing == null || !ringing.isTimer) return false
    if (timerId == null || timerId <= 0L) return true
    return ringing.id == timerId
}

/**
 * The ringer.
 *
 * ## Why this one *is* a foreground service
 *
 * Unlike the timer and stopwatch notifications, which are a timestamp the platform renders, a
 * ringing alarm is genuine ongoing work: a looping `MediaPlayer` and a repeating vibration that
 * must keep running with the screen off and the app long since swapped out. That is what a
 * foreground service is for. It is started from an exact alarm's broadcast, which grants the
 * temporary allowlist that makes a background start legal.
 *
 * Android 14+ uses `systemExempted`: this USE_EXACT_ALARM app continues user alarms
 * and timer alerts, including vibration-only alerts. Older releases use `mediaPlayback`.
 * The manifest selects the type through a versioned integer resource.
 *
 * ## Audio
 *
 * `USAGE_ALARM` is the whole ballgame. It routes to the alarm stream, so the alarm sounds at alarm
 * volume rather than media volume, respecting system interruption policy. `setLooping` because an alarm that plays a four-second ringtone once is not one.
 *
 * ## Giving up
 *
 * [app.lclock.data.AlarmSettings.silenceAfterMinutes] is enforced here rather than by the
 * UI, because by then there may be no UI. When it expires the service stops itself, which is also
 * what makes the notification disappear.
 */
class AlarmService : Service() {

    private val sound by lazy { AlarmAudio(this) }
    private var vibrator: Vibrator? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val starts = Mutex()
    private var active = false
    private var silenceJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notifications.ensureChannels(this)
        when (intent?.action) {
            ACTION_START -> startRinging(intent.getLongExtra(AlarmReceiver.EXTRA_ID, -1L), intent.getLongExtra(UpcomingAlarm.AT, 0), startId)
            ACTION_START_TIMER -> startTimerChime(intent.getLongExtra(AlarmReceiver.EXTRA_ID, -1L), startId)
            // Wait for a start that is still loading, so this cannot stop it before it rings.
            else -> scope.launch { starts.withLock { if (!active) stopWithoutRinging(startId) } }
        }
        // Not sticky: a restarted ringer with no intent has no idea which alarm it is, and an
        // alarm that resurrects itself after the user killed the app is a bug report.
        return START_NOT_STICKY
    }

    private fun startRinging(id: Long, at: Long, startId: Int) {
        scope.launch {
            starts.withLock {
                val unlocked = this@AlarmService.credentialStorageAvailable()
                val store = if (unlocked) ClockStore(this@AlarmService) else null
                val alarm = if (store != null) {
                    store.alarmsNow().firstOrNull { it.id == id }
                } else {
                    DirectBootAlarmStore.read(this@AlarmService).firstOrNull { it.id == id }
                }
                if (alarm == null || (at > 0 && alarm.skippedOccurrenceMillis != at)) {
                    // A stale start must neither resurrect a deleted alarm nor stop another ringer.
                    if (!active) stopWithoutRinging(startId)
                    return@launch
                }
                val silenceMinutes = if (store != null) {
                    store.settingsNow().alarms.silenceAfterMinutes
                } else {
                    AlarmSettings().silenceAfterMinutes
                }
                ring(
                    ringing = Ringing(
                        id = id,
                        isTimer = false,
                        label = alarm.label,
                        startedAtMillis = System.currentTimeMillis(),
                    ),
                    notification = ringingNotification(this@AlarmService, id, alarm.label.ifBlank { "Alarm" }),
                    uri = alarm.soundUri,
                    shouldVibrate = alarm.vibrate,
                    pattern = ALARM_PATTERN,
                    silenceMinutes = silenceMinutes,
                    gradualVolume = alarm.gradualVolume,
                )
            }
        }
    }

    private fun startTimerChime(timerId: Long, startId: Int) {
        scope.launch {
            starts.withLock {
                if (!this@AlarmService.credentialStorageAvailable()) {
                    if (!active) stopWithoutRinging(startId)
                    return@launch
                }
                val store = ClockStore(this@AlarmService)
                val settings = store.settingsNow()
                // A cancel saves first and then counts up, so an unchanged count means this list is current.
                var timers: List<app.lclock.core.ClockTimer>
                do {
                    val stopsBefore = timerStops.get()
                    timers = store.timersNow()
                } while (timerStops.get() != stopsBefore)
                val finished = if (timerId > 0L) {
                    timers.firstOrNull { it.id == timerId && it.state == app.lclock.core.TimerState.FINISHED }
                } else {
                    timers.firstOrNull { it.state == app.lclock.core.TimerState.FINISHED }
                }
                if (finished == null) {
                    if (!active) stopWithoutRinging(startId)
                    return@launch
                }
                ring(
                    ringing = Ringing(
                        id = finished.id,
                        isTimer = true,
                        label = finished.label,
                        startedAtMillis = System.currentTimeMillis(),
                    ),
                    notification = timerNotification(this@AlarmService, finished.id),
                    uri = finished.soundUri ?: settings.timers.soundUri,
                    shouldVibrate = finished.vibrate && settings.timers.vibrate,
                    pattern = TIMER_PATTERN,
                    silenceMinutes = settings.alarms.silenceAfterMinutes,
                )
            }
        }
    }

    private fun ring(
        ringing: Ringing,
        notification: android.app.Notification,
        uri: String?,
        shouldVibrate: Boolean,
        pattern: LongArray,
        silenceMinutes: Int,
        gradualVolume: Boolean = false,
    ) {
        missedByReplacement(_ringing.value, ringing)?.let { missed ->
            Notifications.showMissed(this, missed)
        }
        silenceJob?.cancel()
        sound.stop()
        vibrator?.cancel()
        _ringing.value = ringing
        foreground(notification)
        active = true
        if (uri != SILENT) sound.play(uri, gradualVolume = gradualVolume)
        if (shouldVibrate) vibrate(pattern)
        // This timeout belongs to the active ringer, not a pending replacement's load job.
        silenceJob = scope.launch {
            if (silenceMinutes <= 0) return@launch
            delay(silenceMinutes * 60_000L)
            Notifications.showMissed(this@AlarmService, ringing)
            stopSelf()
        }
    }

    private fun stopWithoutRinging(startId: Int) {
        if (!active) {
            val placeholder = NotificationCompat.Builder(this, Notifications.CHANNEL_TIMER)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle("Alarm")
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            foreground(placeholder)
        }
        stopSelf(startId)
    }

    private fun foreground(n: android.app.Notification) {
        // The two-argument API uses the type declared in the manifest on Android 10+.
        // It also avoids a shared R8 API-29 outline with unrelated widget/boot helpers.
        startForeground(Notifications.ID_RINGING, n)
    }

    private fun vibrate(pattern: LongArray) {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService<VibratorManager>()?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService<Vibrator>()
        }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        // Index 0 restarts the pattern from its first element, i.e. repeat forever.
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs)
    }

    override fun onDestroy() {
        active = false
        _ringing.value = null
        silenceJob?.cancel()
        sound.stop()
        vibrator?.cancel()
        scope.cancel()
        NotificationManagerCompat.from(this).cancel(Notifications.ID_RINGING)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmService"
        const val ACTION_START = "app.lclock.RING"
        const val ACTION_START_TIMER = "app.lclock.RING_TIMER"

        private val _ringing = MutableStateFlow<Ringing?>(null)
        internal val ringing: StateFlow<Ringing?> = _ringing.asStateFlow()

        /** Half a second on, half off: insistent without being a klaxon. */
        private val ALARM_PATTERN = longArrayOf(0, 500, 500)
        private val TIMER_PATTERN = longArrayOf(0, 300, 200, 300, 900)

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmService::class.java))
        }

        private val timerStops = AtomicInteger()
        private val mainHandler = Handler(Looper.getMainLooper())

        /** Call after the timer change is saved. Never stops a ringing alarm. */
        fun stopTimer(context: Context, timerId: Long?) {
            timerStops.incrementAndGet()
            // On the main thread, where the chime starts, so the two cannot overlap.
            mainHandler.post { if (timerActionStopsRinger(ringing.value, timerId)) stop(context) }
        }

        internal fun canUseFullScreenIntent(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
            return context.getSystemService<NotificationManager>()?.canUseFullScreenIntent() ?: false
        }

        private fun ringingNotification(context: Context, id: Long, label: String): android.app.Notification {
            val builder = NotificationCompat.Builder(context, Notifications.CHANNEL_ALARM)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle(label)
                .setContentText("Alarm")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                // Android 14+ may allow ongoing notifications to be swiped away.
                // Treat that explicit dismissal like the visible Dismiss action.
                .setDeleteIntent(Notifications.broadcast(context, ClockActionReceiver.ACTION_DISMISS, 12, id))
                .setContentIntent(AlarmRingActivity.intent(context, id, label))
                .addAction(0, "Snooze", Notifications.broadcast(context, ClockActionReceiver.ACTION_SNOOZE, 10, id))
                .addAction(0, "Dismiss", Notifications.broadcast(context, ClockActionReceiver.ACTION_DISMISS, 11, id))

            if (canUseFullScreenIntent(context)) {
                // The full-screen intent is what wakes the device and puts the dismiss screen in
                // front of a locked phone.
                builder.setFullScreenIntent(AlarmRingActivity.intent(context, id, label), true)
            } else {
                // On API 34+ without USE_FULL_SCREEN_INTENT, degrade cleanly to a high-priority
                // actionable notification with Snooze/Dismiss intact.
                Log.w(TAG, "Full-screen intent permission denied (API 34+); falling back to high-priority notification for alarm id=$id")
            }
            return builder.build()
        }

        private fun timerNotification(context: Context, id: Long) =
            NotificationCompat.Builder(context, Notifications.CHANNEL_ALARM)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle("Timer")
                .setContentText("Time's up")
                .setDeleteIntent(Notifications.broadcast(context, ClockActionReceiver.ACTION_TIMER_CANCEL, 25, id))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setContentIntent(Notifications.openApp(context, Notifications.TAB_TIMERS))
                .addAction(0, "Dismiss", Notifications.broadcast(context, ClockActionReceiver.ACTION_TIMER_CANCEL, 24, id))
                .build()
    }
}
