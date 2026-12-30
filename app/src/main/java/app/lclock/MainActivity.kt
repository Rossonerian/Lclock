package app.lclock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.lclock.alarm.AlarmRingActivity
import app.lclock.alarm.AlarmService
import app.lclock.alarm.Notifications
import app.lclock.alarm.Ringing
import app.lclock.ui.LClockApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val RINGER_STOP_GRACE_MS = 500L

/** Without its notification a ringing alarm has no Stop button, so the app must open one itself. */
internal fun mustOpenRingingScreen(ringing: Ringing?, notificationVisible: Boolean): Boolean =
    ringing != null && !ringing.isTimer && !notificationVisible

class MainActivity : ComponentActivity() {

    private var startTab by mutableStateOf<String?>(null)
    private var navigationRequestId by mutableLongStateOf(0L)

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyClockOrientationPolicy()
    }

    override fun onResume() {
        super.onResume()
        applyClockOrientationPolicy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.enableEdgeToEdge(window)
        applyClockOrientationPolicy()
        startTab = intent?.getStringExtra(Notifications.EXTRA_TAB)
        navigationRequestId = savedInstanceState?.getLong("navigationRequestId") ?: 0L
        setContent { LClockApp(startTab = startTab, startRequestId = navigationRequestId) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                AlarmService.ringing.collectLatest { ringing ->
                    // Stop and Snooze close the ringing screen just before the ringer ends. Waiting
                    // lets that finish, so the screen does not flash up again.
                    delay(RINGER_STOP_GRACE_MS)
                    if (ringing != null &&
                        mustOpenRingingScreen(ringing, Notifications.canShowRinging(this@MainActivity))
                    ) {
                        startActivity(AlarmRingActivity.launchIntent(this@MainActivity, ringing.id, ringing.label))
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        startTab = intent.getStringExtra(Notifications.EXTRA_TAB)
        navigationRequestId++
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("navigationRequestId", navigationRequestId)
    }
}
