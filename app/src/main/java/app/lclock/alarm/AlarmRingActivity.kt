package app.lclock.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.lclock.applyClockOrientationPolicy
import app.lclock.data.ClockSettings
import app.lclock.data.ClockStore
import app.lclock.data.credentialStorageAvailable
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.glass.GlassAmbientBackground
import app.lclock.design.glass.GlassPresets
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.glass.LocalSolidGlass
import app.lclock.design.glass.effectiveGlassTier
import app.lclock.design.glass.isHighContrastEnabled
import app.lclock.design.glass.resolveGlassTier
import app.lclock.design.theme.LClockTheme
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.rememberSystem24HourFormat
import app.lclock.ui.rememberWallTicker
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalTime

/**
 * Full-screen lockscreen ringing experience in Liquid Glass.
 */
class AlarmRingActivity : ComponentActivity() {

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyClockOrientationPolicy()
    }

    override fun onResume() {
        super.onResume()
        applyClockOrientationPolicy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        applyClockOrientationPolicy()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }

        val id = intent.getLongExtra(AlarmReceiver.EXTRA_ID, -1L)
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
        val store = ClockStore(applicationContext)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        lifecycleScope.launch {
            AlarmService.ringing.collect { current ->
                if (current == null || current.isTimer || current.id != id) {
                    finish()
                }
            }
        }

        setContent {
            val settingsFlow = androidx.compose.runtime.remember(store) {
                if (applicationContext.credentialStorageAvailable()) {
                    store.settings.map { it as ClockSettings? }
                } else {
                    flowOf(ClockSettings())
                }
            }
            val loadedSettings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
            val settings = loadedSettings ?: ClockSettings()
            val context = LocalContext.current
            val deviceTier = resolveGlassTier(context)
            val highContrast = isHighContrastEnabled(context)
            val solidGlass = settings.theme.reduceTransparency || highContrast
            val glassTier = effectiveGlassTier(deviceTier, settings.theme.reduceTransparency, highContrast)
            val glassStyle = GlassPresets.ClearGlass

            LClockTheme(settings.theme) {
                CompositionLocalProvider(
                    LocalGlassStyle provides glassStyle,
                    LocalGlassTier provides glassTier,
                    LocalSolidGlass provides solidGlass,
                ) {
                    RingingScreen(
                        label = label,
                        snoozeMinutes = settings.alarms.snoozeMinutes,
                        onSnooze = {
                            sendBroadcast(action(ClockActionReceiver.ACTION_SNOOZE, id))
                            finish()
                        },
                        onDismiss = {
                            sendBroadcast(action(ClockActionReceiver.ACTION_DISMISS, id))
                            finish()
                        },
                    )
                }
            }
        }
    }

    private fun action(name: String, id: Long) =
        Intent(this, ClockActionReceiver::class.java)
            .setPackage(packageName)
            .setAction(name)
            .putExtra(AlarmReceiver.EXTRA_ID, id)

    companion object {
        const val EXTRA_LABEL = "label"

        fun intent(context: Context, id: Long, label: String): PendingIntent =
            PendingIntent.getActivity(
                context,
                id.toInt(),
                Intent(context, AlarmRingActivity::class.java)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(AlarmReceiver.EXTRA_ID, id)
                    .putExtra(EXTRA_LABEL, label),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}

@Composable
private fun RingingScreen(
    label: String,
    snoozeMinutes: Int,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
) {
    val now by rememberWallTicker()
    val time = LocalTime.now()
    val is24Hour = rememberSystem24HourFormat()
    val formattedTime = if (is24Hour) {
        "%02d:%02d".format(time.hour, time.minute)
    } else {
        "%d:%02d %s".format((time.hour % 12).takeIf { it != 0 } ?: 12, time.minute, if (time.hour < 12) "AM" else "PM")
    }
    val backdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            GlassAmbientBackground(animate = true)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(24.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = formattedTime,
                    style = LClockTypography.HeroDisplay,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = label.ifBlank { "Alarm" },
                    style = LClockTypography.SectionTitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LiquidButton(
                    onClick = onDismiss,
                    backdrop = backdrop,
                    variant = LiquidButtonVariant.PRIMARY_TINTED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .semantics { contentDescription = "Dismiss alarm" },
                ) {
                    Text("Dismiss", style = LClockTypography.SectionTitle)
                }

                LiquidButton(
                    onClick = onSnooze,
                    backdrop = backdrop,
                    variant = LiquidButtonVariant.CLEAR_GLASS,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .semantics { contentDescription = "Snooze alarm for $snoozeMinutes minutes" },
                ) {
                    Text("Snooze · $snoozeMinutes min", style = LClockTypography.BodyStrong)
                }
            }
        }
    }
}
