package app.lclock.ui

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lclock.data.HourFormat

/** The user's "Time format" setting. */
internal val LocalHourFormat = staticCompositionLocalOf { HourFormat.SYSTEM }

internal fun HourFormat.use24Hour(system24h: Boolean): Boolean = when (this) {
    HourFormat.SYSTEM -> system24h
    HourFormat.H12 -> false
    HourFormat.H24 -> true
}

/** The user's setting, or the phone's own format when it is left on the system default. */
@Composable
internal fun rememberUse24HourFormat(): Boolean = LocalHourFormat.current.use24Hour(rememberSystem24HourFormat())

/** Event-driven: updates visible text after system preference changes without polling. */
@Composable
internal fun rememberSystem24HourFormat(): Boolean {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales.toLanguageTags()
    var use24h by remember(context) { mutableStateOf(DateFormat.is24HourFormat(context)) }
    DisposableEffect(context, owner, locale) {
        fun refresh() { use24h = DateFormat.is24HourFormat(context) }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        val lifecycle = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        context.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.TIME_12_24), false, observer)
        owner.lifecycle.addObserver(lifecycle)
        refresh()
        onDispose {
            context.contentResolver.unregisterContentObserver(observer)
            owner.lifecycle.removeObserver(lifecycle)
        }
    }
    return use24h
}
