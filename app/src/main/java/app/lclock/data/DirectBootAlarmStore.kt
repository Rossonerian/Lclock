package app.lclock.data

import android.content.Context
import android.content.SharedPreferences
import app.lclock.core.Alarm
import app.lclock.core.normalizedSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-encrypted (Direct Boot) mirror of active alarms.
 *
 * Preferences DataStore lives in credential-protected storage, which is inaccessible after reboot
 * until the user's first unlock (`LOCKED_BOOT_COMPLETED` -> `USER_UNLOCKED`). Mirroring the
 * active/snoozed alarms here via [Context.createDeviceProtectedStorageContext] lets
 * [app.lclock.alarm.BootReceiver], [app.lclock.alarm.AlarmReceiver], and
 * [app.lclock.alarm.AlarmService] schedule and ring alarms before first unlock.
 */
object DirectBootAlarmStore {

    private const val PREFS_NAME = "direct_boot_alarms"
    private const val KEY_ALARMS = "alarms_json"
    private const val KEY_LOCKED_DIRTY = "locked_dirty"

    /**
     * Mirrors [alarms] into device-protected storage when credential storage is unlocked.
     * Safe to call from any thread; no-ops while the device is still locked.
     */
    fun mirrorIfUnlocked(context: Context, alarms: List<Alarm>) {
        if (!context.credentialStorageAvailable()) return
        val active = filterForDirectBoot(alarms)
        synchronized(this) {
            runCatching {
                prefs(context).edit()
                    .putString(KEY_ALARMS, encode(active))
                    .putBoolean(KEY_LOCKED_DIRTY, false)
                    .commit()
            }
        }
    }

    /** Reads the mirrored alarms from device-protected storage. */
    fun read(context: Context): List<Alarm> = synchronized(this) {
        runCatching {
            decode(prefs(context).getString(KEY_ALARMS, null))
        }.getOrDefault(emptyList())
    }

    /**
     * Returns the Direct Boot snapshot if alarms were fired or snoozed while locked, or null if
     * no locked-mode mutations are waiting to be reconciled back into [ClockStore].
     */
    internal fun readLockedDirty(context: Context): List<Alarm>? = synchronized(this) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_LOCKED_DIRTY, false)) return@synchronized null
        runCatching {
            decode(p.getString(KEY_ALARMS, null))
        }.getOrNull()
    }

    internal fun reconcileLockedChanges(unlocked: List<Alarm>, locked: List<Alarm>): List<Alarm> {
        if (locked.isEmpty()) return unlocked
        val byId = locked.associateBy { it.id }
        return unlocked.map { existing -> byId[existing.id] ?: existing }
    }

    /**
     * Atomically transforms the device-protected alarm list while locked (e.g. firing a one-shot
     * or snoozing before first unlock). Preserves updated entries (such as a just-fired one-shot's
     * `skippedOccurrenceMillis`) so the ringer service can validate the firing occurrence.
     */
    internal fun update(context: Context, transform: (List<Alarm>) -> List<Alarm>): List<Alarm> =
        synchronized(this) {
            val prefs = prefs(context)
            val current = decode(prefs.getString(KEY_ALARMS, null))
            val next = transform(current).map { it.normalizedSchedule() }
            runCatching {
                prefs.edit()
                    .putString(KEY_ALARMS, encode(next))
                    .putBoolean(KEY_LOCKED_DIRTY, true)
                    .commit()
            }
            next
        }

    internal fun filterForDirectBoot(alarms: List<Alarm>): List<Alarm> =
        alarms.map { it.normalizedSchedule() }
            .filter { (it.enabled || it.snoozedUntilMillis != null) && it.invalidSpecificDate == null }

    internal fun encode(alarms: List<Alarm>): String = JSONArray().apply {
        alarms.forEach { original ->
            val a = original.normalizedSchedule()
            put(
                JSONObject()
                    .put("id", a.id)
                    .put("time", a.time.toSecondOfDay())
                    .put("label", a.label)
                    .put("days", JSONArray(a.days.map { it.value }))
                    .put("enabled", a.enabled)
                    .put("vibrate", a.vibrate)
                    .put("gradualVolume", a.gradualVolume)
                    .apply { a.soundUri?.let { put("sound", it) } }
                    .apply { a.snoozedUntilMillis?.let { put("snoozed", it) } }
                    .apply { a.skippedOccurrenceMillis?.let { put("skippedOccurrence", it) } }
                    .apply { a.skippedOccurrenceDate?.let { put("skippedDate", it.toString()) } }
                    .apply { (a.specificDate?.toString() ?: a.invalidSpecificDate)?.let { put("specificDate", it) } }
            )
        }
    }.toString()

    internal fun decode(raw: String?): List<Alarm> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.getJSONObject(i)
                    val daysArr = o.optJSONArray("days")
                    val days = if (daysArr != null) {
                        (0 until daysArr.length()).mapNotNull { idx ->
                            runCatching { DayOfWeek.of(daysArr.getInt(idx)) }.getOrNull()
                        }.toSet()
                    } else {
                        emptySet()
                    }
                    val rawDate = if (o.has("specificDate") && !o.isNull("specificDate")) o.get("specificDate") else null
                    val date = (rawDate as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    val sound = if (o.has("sound") && !o.isNull("sound")) o.optString("sound").takeIf { it.isNotEmpty() } else null
                    val skippedDate = if (o.has("skippedDate") && !o.isNull("skippedDate")) {
                        runCatching { LocalDate.parse(o.optString("skippedDate")) }.getOrNull()
                    } else null

                    Alarm(
                        id = o.getLong("id"),
                        time = LocalTime.ofSecondOfDay(o.getLong("time")),
                        label = o.optString("label", ""),
                        days = days,
                        enabled = o.optBoolean("enabled", true),
                        vibrate = o.optBoolean("vibrate", true),
                        gradualVolume = o.optBoolean("gradualVolume", false),
                        soundUri = sound,
                        snoozedUntilMillis = o.optLong("snoozed").takeIf { it > 0L },
                        skippedOccurrenceMillis = o.optLong("skippedOccurrence").takeIf { it > 0L },
                        skippedOccurrenceDate = skippedDate,
                        specificDate = date,
                        invalidSpecificDate = rawDate?.takeIf { date == null }?.toString(),
                    ).normalizedSchedule()
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    private fun prefs(context: Context): SharedPreferences {
        val deContext = if (context.isDeviceProtectedStorage) context else context.createDeviceProtectedStorageContext()
        return deContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
}
