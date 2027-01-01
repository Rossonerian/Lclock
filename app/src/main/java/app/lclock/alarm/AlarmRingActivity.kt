package app.lclock.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.lclock.applyClockOrientationPolicy
import app.lclock.data.ClockSettings
import app.lclock.data.ClockStore
import app.lclock.data.DarkMode
import app.lclock.data.credentialStorageAvailable
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionLevel
import app.lclock.design.motion.SystemMotionScale
import app.lclock.design.theme.LClockTheme
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.LocalHourFormat
import app.lclock.ui.rememberUse24HourFormat
import app.lclock.ui.rememberWallTicker
import app.lclock.ui.responsive.LocalAppWindowSizeInfo
import app.lclock.ui.responsive.rememberAppWindowSizeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Full-screen lockscreen ringing experience.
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
            val settingsFlow = remember(store) {
                if (applicationContext.credentialStorageAvailable()) {
                    store.settings.map { it as ClockSettings? }
                } else {
                    flowOf(ClockSettings())
                }
            }
            val loadedSettings by settingsFlow.collectAsStateWithLifecycle(initialValue = null)
            val settings = loadedSettings ?: ClockSettings()
            val context = LocalContext.current
            val motionLevel = SystemMotionScale.resolve(
                context,
                settings.theme.motionLevelOverride.toMotionLevelOrNull(),
            )
            val windowSizeInfo = rememberAppWindowSizeInfo()

            LClockTheme(settings.theme.copy(darkMode = DarkMode.DARK)) {
                CompositionLocalProvider(
                    LocalHourFormat provides settings.world.hourFormat,
                    LocalMotionLevel provides motionLevel,
                    LocalAppWindowSizeInfo provides windowSizeInfo,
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

        fun launchIntent(context: Context, id: Long, label: String): Intent =
            Intent(context, AlarmRingActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(AlarmReceiver.EXTRA_ID, id)
                .putExtra(EXTRA_LABEL, label)

        fun intent(context: Context, id: Long, label: String): PendingIntent =
            PendingIntent.getActivity(
                context,
                id.toInt(),
                launchIntent(context, id, label),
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
    val is24Hour = rememberUse24HourFormat()
    val locale = LocalConfiguration.current.locales[0]
    val localDateTime = remember(now) {
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault())
    }
    val formattedTime = remember(localDateTime, is24Hour, locale) {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        localDateTime.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
    val formattedDate = remember(localDateTime, locale) {
        localDateTime.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
    }
    val alarmTitle = label.ifBlank { "Alarm" }
    val motionLevel = LocalMotionLevel.current
    val windowSizeInfo = LocalAppWindowSizeInfo.current
    val useSideBySide =
        windowSizeInfo.screenWidthDp > windowSizeInfo.screenHeightDp || windowSizeInfo.isHeightCompact

    val decorativeScale = if (motionLevel == MotionLevel.STANDARD) {
        val transition = rememberInfiniteTransition(label = "ringingGlow")
        val animated by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ringingGlowScale",
        )
        animated
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Drawn, not laid out: the circle is wider than a phone, and a sized box would be squeezed.
        val colors = MaterialTheme.colorScheme
        val circleColor = remember(colors) {
            ringingCircleColor(colors.primaryContainer, colors.background, colors.onSurfaceVariant)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = circleColor,
                radius = 400.dp.toPx() * decorativeScale,
                center = androidx.compose.ui.geometry.Offset(size.width / 2f, 70.dp.toPx()),
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            val viewportMinHeight = maxHeight
            val scrollState = rememberScrollState()

            if (useSideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportMinHeight)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    ClockHeaderBlock(
                        title = alarmTitle,
                        timeText = formattedTime,
                        dateText = formattedDate,
                        modifier = Modifier.weight(1f),
                    )
                    AlarmActionBlock(
                        snoozeMinutes = snoozeMinutes,
                        onSnooze = onSnooze,
                        onDismiss = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportMinHeight)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    ClockHeaderBlock(
                        title = alarmTitle,
                        timeText = formattedTime,
                        dateText = formattedDate,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(32.dp))
                    AlarmActionBlock(
                        snoozeMinutes = snoozeMinutes,
                        onSnooze = onSnooze,
                        onDismiss = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockHeaderBlock(
    title: String,
    timeText: String,
    dateText: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = LClockTypography.SectionTitle.copy(
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        ShrinkToFitTimeText(
            text = timeText,
            baseStyle = LClockTypography.HeroDisplay.copy(
                fontSize = 132.sp,
                lineHeight = 132.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-5).sp,
                fontFeatureSettings = "tnum",
            ),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = dateText,
            style = LClockTypography.Body.copy(
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AlarmActionBlock(
    snoozeMinutes: Int,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snoozeDurationText = "$snoozeMinutes minute${if (snoozeMinutes == 1) "" else "s"}"
    var holdState by remember { mutableStateOf(HoldToStopState()) }

    DisposableEffect(Unit) {
        onDispose { holdState = holdState.reset() }
    }

    LaunchedEffect(holdState.isHolding) {
        if (!holdState.isHolding) return@LaunchedEffect
        while (holdState.isHolding) {
            val next = holdState.advance(SystemClock.elapsedRealtime())
            holdState = next
            if (next.isDone) {
                onDismiss()
                break
            }
            delay(16L)
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = onSnooze,
            shape = RoundedCornerShape(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 132.dp)
                .semantics {
                    contentDescription = "Snooze alarm for $snoozeDurationText"
                },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Snooze",
                    style = LClockTypography.SectionTitle.copy(
                        fontSize = 34.sp,
                        lineHeight = 39.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = snoozeDurationText,
                    style = LClockTypography.Body.copy(
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(64.dp))

        val ringTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
        val ringProgressColor = MaterialTheme.colorScheme.primary

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .focusable()
                .onKeyEvent { event ->
                    val isActivationKey =
                        event.key == Key.Enter ||
                            event.key == Key.NumPadEnter ||
                            event.key == Key.Spacebar ||
                            event.key == Key.DirectionCenter
                    if (isActivationKey && event.type == KeyEventType.KeyUp) {
                        onDismiss()
                        true
                    } else {
                        false
                    }
                }
                .semantics(mergeDescendants = true) {
                    contentDescription = "Stop alarm"
                    role = Role.Button
                    onClick(label = "Stop alarm") {
                        onDismiss()
                        true
                    }
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        holdState = holdState.start(SystemClock.elapsedRealtime())
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val activePointer = event.changes.firstOrNull { it.pressed }
                                if (activePointer == null ||
                                    activePointer.isConsumed ||
                                    activePointer.position.x < 0f ||
                                    activePointer.position.x > size.width.toFloat() ||
                                    activePointer.position.y < 0f ||
                                    activePointer.position.y > size.height.toFloat()
                                ) {
                                    holdState = holdState.reset()
                                    break
                                }
                                // Keep a drifting finger from turning the hold into a scroll.
                                event.changes.forEach { it.consume() }
                            }
                        } finally {
                            if (holdState.isHolding && !holdState.isDone) {
                                holdState = holdState.reset()
                            }
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = androidx.compose.ui.geometry.Size(
                    width = size.width - strokeWidth,
                    height = size.height - strokeWidth,
                )
                val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                drawArc(
                    color = ringTrackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth),
                )
                if (holdState.progress > 0f) {
                    drawArc(
                        color = ringProgressColor,
                        startAngle = -90f,
                        sweepAngle = 360f * holdState.progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }

            Text(
                text = "Stop",
                style = LClockTypography.SectionTitle.copy(
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = if (holdState.isHolding) "Keep holding" else "Hold to stop",
            style = LClockTypography.Body.copy(
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ShrinkToFitTimeText(
    text: String,
    baseStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val fittedStyle = remember(text, baseStyle, maxWidthPx, density.fontScale) {
            var sizeSp = baseStyle.fontSize.value
            val minSizeSp = 24f
            var candidate = baseStyle.copy(
                fontSize = sizeSp.sp,
                lineHeight = sizeSp.sp,
                fontFeatureSettings = "tnum",
            )
            while (sizeSp > minSizeSp) {
                val measured = textMeasurer.measure(
                    text = text,
                    style = candidate,
                    maxLines = 1,
                    softWrap = false,
                )
                if (measured.size.width <= maxWidthPx && !measured.didOverflowWidth) {
                    break
                }
                sizeSp = (sizeSp - 4f).coerceAtLeast(minSizeSp)
                candidate = baseStyle.copy(
                    fontSize = sizeSp.sp,
                    lineHeight = sizeSp.sp,
                    letterSpacing = (baseStyle.letterSpacing.value * (sizeSp / baseStyle.fontSize.value)).sp,
                    fontFeatureSettings = "tnum",
                )
            }
            candidate
        }
        Text(
            text = text,
            style = fittedStyle,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}
