package app.lclock.ui

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.lclock.alarm.AlarmScheduler
import app.lclock.alarm.AlarmService
import app.lclock.alarm.Notifications
import app.lclock.alarm.TimerScheduler
import app.lclock.core.Alarm
import app.lclock.core.withAddedSeconds
import app.lclock.core.ClockTimer
import app.lclock.core.Lap
import app.lclock.core.Stopwatch
import app.lclock.core.TimerState
import app.lclock.core.WorldCity
import app.lclock.core.normalizedSchedule
import app.lclock.core.canEnable
import app.lclock.core.dateIssue
import app.lclock.core.preservingDismissal
import app.lclock.data.BootIdentity
import app.lclock.data.ClockSettings
import app.lclock.data.ClockStore
import app.lclock.data.DirectBootAlarmStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId

/**
 * A frame-paced clock, for anything that has to look continuous.
 *
 * `withFrameMillis` rather than a fixed `delay`: the stopwatch shows hundredths, and a counter
 * sampled on its own schedule beats against the display's refresh and visibly stutters. Tying the
 * read to Compose's own frame clock gives one sample per drawn frame, which is both the minimum
 * needed and the maximum useful. It also stops on its own when the composition leaves the screen.
 */
@Composable
fun rememberElapsedTicker(active: Boolean = true): State<Long> =
    produceState(initialValue = SystemClock.elapsedRealtime(), active) {
        while (active) {
            withFrameMillis { }
            value = SystemClock.elapsedRealtime()
        }
    }

/**
 * A wall-clock ticker at [periodMillis].
 *
 * The world clock and the alarm list change once a second at most, and waking every frame to
 * re-derive six time zones would burn battery for nothing. It re-aligns to the second boundary
 * each tick so the displayed seconds turn over when they should rather than drifting.
 */
@Composable
fun rememberWallTicker(periodMillis: Long = 1000L): State<Long> =
    produceState(initialValue = System.currentTimeMillis(), periodMillis) {
        while (true) {
            val now = System.currentTimeMillis()
            value = now
            delay(periodMillis - (now % periodMillis))
        }
    }

/**
 * The whole app's state, read from and written to [ClockStore].
 *
 * Nothing is held in memory as the source of truth. Every mutation writes the store and the flows
 * come back around. That is what makes a notification button and an on-screen button the same
 * operation, and what makes the app correct after being killed. The cost is one extra hop per
 * press, which for a clock is free.
 *
 * Scheduling is a *consequence* of a write, not a parallel path: `AlarmScheduler` and
 * `TimerScheduler` are called with the value that was just persisted, so the store and
 * `AlarmManager` cannot disagree.
 */
class ClockViewModel(app: Application) : AndroidViewModel(app) {

    private val store = ClockStore(app)
    private val ctx get() = getApplication<Application>()

    private val initialSettings: ClockSettings = runBlocking {
        store.settingsNow()
    }

    val settings: StateFlow<ClockSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, initialSettings)
    val alarms: StateFlow<List<Alarm>> =
        store.alarms.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val cities: StateFlow<List<WorldCity>> =
        store.cities.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val timers: StateFlow<List<ClockTimer>> =
        store.timers.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val timer: StateFlow<ClockTimer?> =
        store.timer.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _stopwatch = MutableStateFlow(Stopwatch())
    val stopwatch: StateFlow<Stopwatch> = _stopwatch.asStateFlow()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val homeZone: ZoneId = ZoneId.systemDefault()

    init {
        viewModelScope.launch {
            store.settings.collect {
                _isSettingsLoaded.value = true
            }
        }
        viewModelScope.launch {
            store.stopwatch.collect { sw ->
                _stopwatch.value = sw
            }
        }
        // The first run has never scheduled anything, and a reinstall wipes AlarmManager. Doing it
        // on launch is cheap and covers both without a separate first-run flag.
        viewModelScope.launch {
            Notifications.ensureChannels(ctx)
            val currentAlarms = store.alarmsNow()
            DirectBootAlarmStore.mirrorIfUnlocked(ctx, currentAlarms)
            AlarmScheduler.scheduleAll(ctx, currentAlarms)
            val recovery = store.recoverAfterBoot()
            if (recovery.timerChanged || recovery.timers.any { it.state == TimerState.RUNNING }) {
                TimerScheduler.syncAll(ctx, recovery.timers)
            }
            if (recovery.stopwatchChanged) {
                Notifications.showStopwatch(ctx, recovery.stopwatch)
            }
        }
    }

    /* ── Settings ───────────────────────────────────────────────────────────────────────────── */

    /**
     * Returns Unit, not the Job, so it can be passed where `((ClockSettings) -> ClockSettings) ->
     * Unit` is expected. Nothing else has to be notified: silence-after, snooze length and the
     * timer sound are all read from the store at the moment they are needed, by whichever receiver
     * or service needs them.
     */
    fun updateSettings(block: (ClockSettings) -> ClockSettings) {
        viewModelScope.launch { store.update(block) }
    }

    /* ── Alarms ─────────────────────────────────────────────────────────────────────────────── */

    fun toggleAlarm(id: Long, onEnabled: (Alarm) -> Unit = {}, onInvalid: (Alarm) -> Unit = {}) = viewModelScope.launch {
        var invalid: Alarm? = null
        val next = store.updateAlarms { list -> list.map {
            if (it.id != id) it else {
                val now = java.time.ZonedDateTime.now()
                val enabling = !it.enabled || (it.hasSpecificDate && it.nextFire(now) == null)
                if (enabling && !it.canEnable(now)) {
                    invalid = it
                    it
                } else it.copy(enabled = enabling, snoozedUntilMillis = null,
                    skippedOccurrenceMillis = null, skippedOccurrenceDate = null).normalizedSchedule()
            }
        } }
        if (invalid != null) { onInvalid(invalid!!); return@launch }
        next.firstOrNull { it.id == id }?.let { a ->
            if (a.enabled) { AlarmScheduler.schedule(ctx, a); onEnabled(a) }
            else AlarmScheduler.cancel(ctx, id)
        }
    }

    /** Date validation repeats inside the persistence transaction to cover save/unlock races. */
    fun saveAlarm(draft: Alarm, onSaved: (Alarm) -> Unit = {}, onInvalid: (Alarm) -> Unit = {}) = viewModelScope.launch {
        val id = if (draft.id == 0L) store.nextId() else draft.id
        var alarm = draft.copy(id = id)
        var invalid = false
        store.updateAlarms { current ->
            val proposed = draft.copy(id = id).preservingDismissal(current.firstOrNull { it.id == id })
            if (draft.enabled && proposed.dateIssue(java.time.ZonedDateTime.now()) != null) {
                invalid = true
                current
            } else {
                alarm = proposed.normalizedSchedule()
                (if (current.any { it.id == id }) current.map { if (it.id == id) alarm else it }
                else current + alarm).sortedWith(compareBy({ it.time.hour }, { it.time.minute }))
            }
        }
        if (invalid) { onInvalid(draft); return@launch }
        AlarmScheduler.schedule(ctx, alarm)
        onSaved(alarm)
    }

    fun deleteAlarm(id: Long) = viewModelScope.launch {
        // The UI owns the short exit animation now, so the persisted alarm can be removed
        // immediately. AlarmsScreen retains the card visually until its exit completes.
        store.updateAlarms { list -> list.filterNot { it.id == id } }
        AlarmScheduler.cancel(ctx, id)
    }

    fun deleteAlarms(ids: Set<Long>) = viewModelScope.launch {
        store.updateAlarms { list -> list.filterNot { it.id in ids } }
        ids.forEach { id -> AlarmScheduler.cancel(ctx, id) }
    }

    fun restoreAlarm(alarm: Alarm, index: Int) = viewModelScope.launch {
        val restored = alarm.restoredFor(java.time.ZonedDateTime.now())
        store.updateAlarms { current ->
            current.restoreAt(restored, index) { it.id }
        }
        if (restored.enabled) {
            AlarmScheduler.schedule(ctx, restored)
        }
    }

    /* ── World clock ────────────────────────────────────────────────────────────────────────── */

    var newlyAddedCity by mutableStateOf<String?>(null)
        private set

    fun finishCityEntrance() { newlyAddedCity = null }

    fun addCity(city: WorldCity) = viewModelScope.launch {
        try {
            store.updateCities { current ->
                if (current.none { it.sameLocation(city) }) {
                    newlyAddedCity = city.id
                    current + city
                } else current
            }
        } catch (error: Exception) {
            newlyAddedCity = null
            throw error
        }
    }

    fun removeCities(ids: Set<String>) = viewModelScope.launch {
        store.updateCities { current -> current.filterNot { it.id in ids } }
    }

    fun restoreCity(city: WorldCity, index: Int) = viewModelScope.launch {
        store.updateCities { current ->
            current.restoreAt(city, index) { it.id }
        }
    }

    fun reorderCities(fromIndex: Int, toIndex: Int) = viewModelScope.launch {
        store.updateCities { current ->
            if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
                current
            } else {
                current.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            }
        }
    }

    /* ── Timer ──────────────────────────────────────────────────────────────────────────────── */

    /**
     * Digits fill from the right the way every phone keypad works: "2", "5" reads as 25 seconds,
     * then a third digit pushes it into minutes. Kept in memory rather than the store, because a
     * half-typed duration is not state worth surviving a reboot.
     */
    var timerDigits: String by mutableStateOf("")
        private set

    val draftDuration: Duration
        get() {
            val d = timerDigits.padStart(6, '0')
            return Duration.ofHours(d.substring(0, 2).toLong())
                .plusMinutes(d.substring(2, 4).toLong())
                .plusSeconds(d.substring(4, 6).toLong())
        }

    fun pressDigit(c: Char) {
        if (timerDigits.length >= 6) return
        if (timerDigits.isEmpty() && c == '0') return
        timerDigits += c
    }

    fun backspace() {
        timerDigits = timerDigits.dropLast(1)
    }

    fun resetTimerDraft() {
        timerDigits = ""
    }

    /** Select one of the quick timer presets shown beneath the keypad and start it immediately. */
    fun setTimerPreset(totalSeconds: Int, label: String = "Timer") {
        if (totalSeconds <= 0) {
            timerDigits = ""
            return
        }
        val total = totalSeconds.coerceAtMost(99 * 3600 + 59 * 60 + 59)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        timerDigits = "%02d%02d%02d".format(hours, minutes, seconds).trimStart('0')
        startTimer(label)
    }

    /** The winder. Sets whole minutes, which is what a spring-wound dial can actually express. */
    fun windToMinutes(minutes: Int) {
        timerDigits = if (minutes <= 0) "" else "%d%02d00".format(minutes / 60, minutes % 60).trimStart('0')
    }

    fun startTimer(label: String = "Timer") = startTimerWithDuration(draftDuration, label, clearDraft = true)

    fun startTimerWithDuration(
        total: Duration,
        label: String = "Timer",
        clearDraft: Boolean = false,
    ) = viewModelScope.launch {
        if (total.isZero || total.isNegative) return@launch
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val t = ClockTimer(
            id = store.nextId(),
            label = label.trim(),
            total = total,
            state = TimerState.RUNNING,
            deadlineElapsedMillis = nowElapsed + total.toMillis(),
            bootCount = BootIdentity.currentBootCount(ctx),
            deadlineWallMillis = nowWall + total.toMillis(),
            createdAtWallMillis = nowWall,
        )
        if (clearDraft) timerDigits = ""
        val updated = store.updateTimers { it + t }
        TimerScheduler.syncAll(ctx, updated)
    }

    fun pauseOrResumeTimer(id: Long? = null) = viewModelScope.launch {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val bootCount = BootIdentity.currentBootCount(ctx)
        val updated = store.updateTimers { list ->
            val targetId = id ?: list.firstOrNull()?.id
            list.map { t ->
                if (t.id != targetId) t
                else when (t.state) {
                    TimerState.RUNNING -> t.pausedAt(nowElapsed, bootCount)
                    else -> t.resumedAt(nowElapsed, nowWall, bootCount)
                }
            }
        }
        TimerScheduler.syncAll(ctx, updated)
    }

    fun addSecondsToTimer(seconds: Long, id: Long? = null) = viewModelScope.launch {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val bootCount = BootIdentity.currentBootCount(ctx)
        val updated = store.updateTimers { list ->
            val targetId = id ?: list.firstOrNull()?.id
            list.map { t ->
                if (t.id != targetId) t
                else {
                    val adjusted = t.withAddedSeconds(seconds)
                    if (adjusted.state == TimerState.RUNNING && adjusted.deadlineWallMillis <= 0L) {
                        adjusted.copy(
                            bootCount = bootCount,
                            deadlineWallMillis = nowWall + adjusted.remaining(nowElapsed).toMillis(),
                        )
                    } else if (adjusted.state == TimerState.FINISHED) {
                        // Adding time to a finished timer restarts it cleanly
                        adjusted.copy(
                            state = TimerState.RUNNING,
                            deadlineElapsedMillis = nowElapsed + seconds * 1000L,
                            deadlineWallMillis = nowWall + seconds * 1000L,
                            pausedRemaining = Duration.ZERO,
                            bootCount = bootCount,
                        )
                    } else {
                        adjusted
                    }
                }
            }
        }
        if (updated.none { it.state == TimerState.FINISHED }) AlarmService.stop(ctx)
        TimerScheduler.syncAll(ctx, updated)
    }

    fun addTenSeconds() = addSecondsToTimer(10L, null)

    fun resetTimer(id: Long) = viewModelScope.launch {
        val bootCount = BootIdentity.currentBootCount(ctx)
        val updated = store.updateTimers { list ->
            list.map { t -> if (t.id == id) t.resetToIdle(bootCount) else t }
        }
        if (updated.none { it.state == TimerState.FINISHED }) AlarmService.stop(ctx)
        TimerScheduler.syncAll(ctx, updated)
    }

    fun cancelTimer(id: Long? = null) = viewModelScope.launch {
        val updated = store.updateTimers { list ->
            if (id != null) list.filterNot { it.id == id } else emptyList()
        }
        if (updated.none { it.state == TimerState.FINISHED }) AlarmService.stop(ctx)
        TimerScheduler.syncAll(ctx, updated)
    }

    /* ── Stopwatch ──────────────────────────────────────────────────────────────────────────── */

    fun toggleStopwatch() {
        val sw = _stopwatch.value
        val now = SystemClock.elapsedRealtime()
        val next = sw.toggledAt(now, BootIdentity.currentBootCount(ctx))
        _stopwatch.value = next
        viewModelScope.launch {
            store.putStopwatch(next)
            Notifications.showStopwatch(ctx, next)
        }
    }

    fun lap() {
        val sw = _stopwatch.value
        if (!sw.running) return
        val total = sw.elapsed(SystemClock.elapsedRealtime())
        val previous = sw.laps.firstOrNull()?.total ?: Duration.ZERO
        // Newest first: the list is read from the top and the freshest lap is the one you took.
        val next = sw.copy(laps = listOf(Lap(sw.laps.size + 1, total.minus(previous), total)) + sw.laps)
        _stopwatch.value = next
        viewModelScope.launch {
            store.putStopwatch(next)
            Notifications.showStopwatch(ctx, next)
        }
    }

    fun resetStopwatch() {
        val next = Stopwatch(bootCount = BootIdentity.currentBootCount(ctx))
        _stopwatch.value = next
        viewModelScope.launch {
            store.putStopwatch(next)
            Notifications.hideStopwatch(ctx)
        }
    }

    /** Seeds the first-time alarm picker with a sensible tomorrow-morning one-shot. */
    fun blankAlarm(): Alarm = Alarm(
        id = 0L,
        time = LocalTime.of(7, 0),
        label = "",
        days = emptySet<DayOfWeek>(),
    )
}
