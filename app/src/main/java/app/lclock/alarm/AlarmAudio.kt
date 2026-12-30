package app.lclock.alarm

import android.content.Context
import android.media.*
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import app.lclock.R
import kotlinx.coroutines.*

/** Shared by preview and foreground ringing; never changes the system alarm volume or DND. */
internal class AlarmAudio(private val context: Context, private val looping: Boolean = true) {
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val audio = context.getSystemService(AudioManager::class.java)
    private var focus: AudioFocusRequest? = null
    private var gradualVolume = false
    private var rampDurationMs = VolumeRamp.DEFAULT_DURATION_MS
    var onFinished: (() -> Unit)? = null
    var onStarted: ((String) -> Unit)? = null
    var onFallback: (() -> Unit)? = null
    private val playback: SoundPlayback = SoundPlayback(object : SoundPlayback.Backend {
        override fun requestFocus(changed: (Boolean) -> Unit): Boolean {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes).setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener({ change ->
                    focusChangeAllowsSound(change, looping)?.let(changed)
                }, Handler(Looper.getMainLooper())).build()
            focus = request
            val result = audio.requestAudioFocus(request)
            Log.i("AlarmAudio", "focus=$result")
            return mayPlayAfterRequest(result, looping)
        }
        override fun abandonFocus() { focus?.let { audio.abandonAudioFocusRequest(it) }; focus = null }
        override fun create(source: String): SoundPlayback.Player {
            val media = MediaPlayer()
            media.setWakeMode(context, android.os.PowerManager.PARTIAL_WAKE_LOCK)
            media.setAudioAttributes(attributes)
            media.isLooping = looping
            val handler = Handler(Looper.getMainLooper())
            // Scales only this player (0..1 per channel); the USAGE_ALARM stream level is untouched.
            val ramp = VolumeRampScheduler(object : VolumeSink {
                override fun setVolume(volume: Float) { runCatching { media.setVolume(volume, volume) } }
            }, object : RampTicker {
                override fun schedule(delayMs: Long, action: () -> Unit): Any {
                    val step = Runnable(action)
                    handler.postDelayed(step, delayMs)
                    return step
                }
                override fun cancel(token: Any) { handler.removeCallbacks(token as Runnable) }
            })
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            var onFailure: (() -> Unit)? = null
            var timeout: Runnable? = null
            return object : SoundPlayback.Player {
                override fun prepare(ready: () -> Unit, failed: () -> Unit) {
                    onFailure = failed
                    timeout = Runnable { onFallback?.invoke(); failed() }
                    handler.postDelayed(timeout!!, 5_000)
                    media.setOnPreparedListener { timeout?.let(handler::removeCallbacks); ready() }
                    media.setOnErrorListener { _, _, _ -> onFallback?.invoke(); failed(); true }
                    if (!looping) media.setOnCompletionListener { stop(); onFinished?.invoke() }
                    scope.launch {
                        var descriptor: android.content.res.AssetFileDescriptor? = null
                        try {
                            // Providers (including cloud documents) must never block the UI/ringer thread.
                            withContext(Dispatchers.IO) {
                                descriptor = context.contentResolver.openAssetFileDescriptor(Uri.parse(source), "r")
                            }
                            val fd = checkNotNull(descriptor) { "Audio provider returned no descriptor" }
                            if (fd.declaredLength < 0) media.setDataSource(fd.fileDescriptor)
                            else media.setDataSource(fd.fileDescriptor, fd.startOffset, fd.declaredLength)
                            media.prepareAsync()
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (error: Exception) {
                            Log.w("AlarmAudio", "Audio source unavailable; trying fallback", error)
                            onFallback?.invoke()
                            failed()
                        } finally { runCatching { descriptor?.close() } }
                    }
                }
                override fun start() {
                    runCatching {
                        // Set the first level before playback so a gradual alarm never opens loud.
                        ramp.start(targetVolume = 1f, enabled = gradualVolume, durationMs = rampDurationMs)
                        media.start()
                        Log.i("AlarmAudio", "Playback started on alarm stream")
                        onStarted?.invoke(source)
                    }.onFailure { onFallback?.invoke(); onFailure?.invoke() }
                }
                override fun pause() { runCatching { media.pause(); ramp.stop() } }
                override fun release() { ramp.stop(); timeout?.let(handler::removeCallbacks); scope.cancel(); media.release() }
            }
        }
        override fun exhausted() { Log.e("AlarmAudio", "No playable alarm source"); onFallback?.invoke() }
    })

    /**
     * [gradualVolume] is the ringing alarm's per-alarm flag; pass it from the ringer so the ramp
     * runs only for that alarm. Preview callers use the default and keep instant full volume.
     * Vibration remains the ringer's responsibility and is unaffected by this choice.
     */
    fun play(uri: String?, gradualVolume: Boolean = false,
             rampDurationMs: Long = VolumeRamp.DEFAULT_DURATION_MS) {
        if (uri == app.lclock.data.SILENT) { stop(); return }
        this.gradualVolume = gradualVolume
        this.rampDurationMs = rampDurationMs
        playback.play(listOfNotNull(uri,
            runCatching { RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)?.toString() }.getOrNull(),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString(),
            "android.resource://${context.packageName}/${R.raw.alarm_fallback}").distinct())
    }
    fun pause(): Unit { playback.pause() }
    fun resume(): Unit { playback.resume() }
    fun stop(): Unit { playback.stop() }
}

/**
 * A ringing alarm must never stay silent when Android refuses, delays, or permanently revokes
 * audio focus, whereas sound previews still defer to focus rules.
 */
internal fun mayPlayAfterRequest(result: Int, ringing: Boolean): Boolean =
    ringing || result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED

internal fun focusChangeAllowsSound(change: Int, ringing: Boolean): Boolean? = when (change) {
    AudioManager.AUDIOFOCUS_GAIN -> true
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> false
    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> null
    AudioManager.AUDIOFOCUS_LOSS -> if (ringing) null else false
    else -> null
}
