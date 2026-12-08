package app.lclock.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lclock.alarm.AlarmScheduler
import app.lclock.core.Alarm
import app.lclock.core.humanUntil
import app.lclock.data.WeekStart
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidCard
import app.lclock.design.components.LiquidToggle
import app.lclock.design.theme.LClockColors
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTypography
import app.lclock.design.theme.LocalIsDarkTheme
import app.lclock.ui.rememberSystem24HourFormat
import app.lclock.ui.rememberWallTicker
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.RoundedRectangle
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class AlarmDegradation {
    EXACT_ALARM,
    NOTIFICATIONS,
    FULL_SCREEN_INTENT,
}

internal data class AlarmDegradationInfo(
    val kind: AlarmDegradation,
    val title: String,
    val message: String,
    val settingsIntent: Intent,
)

internal fun primaryAlarmDegradation(
    canScheduleExact: Boolean,
    notificationsEnabled: Boolean,
    canUseFullScreenIntent: Boolean,
): AlarmDegradation? = when {
    !canScheduleExact -> AlarmDegradation.EXACT_ALARM
    !notificationsEnabled -> AlarmDegradation.NOTIFICATIONS
    !canUseFullScreenIntent -> AlarmDegradation.FULL_SCREEN_INTENT
    else -> null
}

internal fun primaryAlarmDegradationInfo(context: Context): AlarmDegradationInfo? {
    val packageUri = Uri.fromParts("package", context.packageName, null)
    val exactOk = AlarmScheduler.canScheduleExact(context)
    val notifOk = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val fsiOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        context.getSystemService(android.app.NotificationManager::class.java)?.canUseFullScreenIntent() ?: true
    } else true
    return when (primaryAlarmDegradation(exactOk, notifOk, fsiOk)) {
        AlarmDegradation.EXACT_ALARM -> AlarmDegradationInfo(
            kind = AlarmDegradation.EXACT_ALARM,
            title = "Exact alarms unavailable",
            message = "Alarms may ring within a 1-minute window until exact alarm access is restored.",
            settingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            },
        )
        AlarmDegradation.NOTIFICATIONS -> AlarmDegradationInfo(
            kind = AlarmDegradation.NOTIFICATIONS,
            title = "Notifications turned off",
            message = "Alarms still ring, but snooze/dismiss notifications will not appear.",
            settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
        AlarmDegradation.FULL_SCREEN_INTENT -> AlarmDegradationInfo(
            kind = AlarmDegradation.FULL_SCREEN_INTENT,
            title = "Full-screen alarms off",
            message = "Ringing alarms will show as a notification banner with Snooze and Dismiss.",
            settingsIntent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri),
        )
        null -> null
    }
}

/**
 * Full-width scannable F-pattern alarm list scrolling underneath the floating dock.
 */
@Composable
fun AlarmsScreen(
    alarms: List<Alarm>,
    weekStart: WeekStart,
    backdrop: Backdrop,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onToggle: (Long) -> Unit,
    onEdit: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
    onAddAlarm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeToken by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeToken++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val degradation = remember(context, resumeToken) { primaryAlarmDegradationInfo(context) }
    val nowMillis by rememberWallTicker(periodMillis = 60_000L)
    val nowZoned = remember(nowMillis) {
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    }
    val use24h = rememberSystem24HourFormat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(
            top = topContentPadding,
            bottom = bottomContentPadding,
            start = LClockSpacing.md,
            end = LClockSpacing.md,
        ),
        verticalArrangement = Arrangement.spacedBy(LClockSpacing.sm),
    ) {
        if (degradation != null) {
            item(key = "degradation_banner") {
                AlarmDegradedBanner(
                    degradation = degradation,
                    backdrop = backdrop,
                    onOpenSettings = {
                        runCatching {
                            context.startActivity(
                                degradation.settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                )
            }
        }

        if (alarms.isEmpty()) {
            item(key = "empty_alarms") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = LClockIcons.AlarmRegular,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                    Text("No alarms set", style = LClockTypography.SectionTitle)
                    Text(
                        "Tap + to add your first alarm.",
                        style = LClockTypography.Body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LiquidButton(
                        onClick = onAddAlarm,
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.PRIMARY_TINTED,
                    ) {
                        Text("Add alarm", style = LClockTypography.BodyStrong)
                    }
                }
            }
        } else {
            items(alarms, key = { it.id }) { alarm ->
                AlarmRowCard(
                    alarm = alarm,
                    nowZoned = nowZoned,
                    use24h = use24h,
                    backdrop = backdrop,
                    onToggle = { onToggle(alarm.id) },
                    onEdit = { onEdit(alarm) },
                    onDelete = { onDelete(alarm) },
                )
            }
        }
    }
}

@Composable
private fun AlarmRowCard(
    alarm: Alarm,
    nowZoned: ZonedDateTime,
    use24h: Boolean,
    backdrop: Backdrop,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val locale = LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val shape = RoundedRectangle(LClockRadius.lg)
    val pattern = if (use24h) "HH:mm" else "h:mm"
    val formattedTime = alarm.time.format(DateTimeFormatter.ofPattern(pattern, locale))
    val meridiem = if (use24h) null else alarm.time.format(DateTimeFormatter.ofPattern("a", locale))
    val nextFire = remember(alarm, nowZoned) { alarm.nextFire(nowZoned) }
    val countdown = nextFire?.let { "in ${humanUntil(nowZoned, it)}" }
    val scheduleText = alarm.repeatLabel(nowZoned.toLocalDate())
    val borderColor = if (alarm.enabled) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onEdit)
            .padding(horizontal = LClockSpacing.md, vertical = 14.dp)
            .alpha(if (alarm.enabled) 1f else 0.72f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = formattedTime,
                    style = LClockTypography.AlarmTime,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (meridiem != null) {
                    Text(
                        text = meridiem,
                        style = LClockTypography.BodyStrong,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (alarm.label.isNotBlank()) {
                    Text(
                        text = alarm.label,
                        style = LClockTypography.BodyStrong,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text("·", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = scheduleText,
                    style = LClockTypography.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (countdown != null) {
                    Text(
                        text = if (alarm.snoozedUntilMillis != null) "Snoozed · $countdown" else countdown,
                        style = LClockTypography.Caption,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (alarm.gradualVolume) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = LClockIcons.SpeakerHigh,
                            contentDescription = "Gradual volume",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Text("Gradual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LiquidToggle(
                selected = { alarm.enabled },
                onSelect = { onToggle() },
                backdrop = backdrop,
                label = "Toggle alarm ${alarm.label.ifBlank { formattedTime }}",
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .semantics { contentDescription = "Delete alarm" },
            ) {
                Icon(
                    imageVector = LClockIcons.Trash,
                    contentDescription = null,
                    tint = if (isDark) LClockColors.DarkInkMuted else LClockColors.LightInkMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun AlarmDegradedBanner(
    degradation: AlarmDegradationInfo,
    backdrop: Backdrop,
    onOpenSettings: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val warningColor = if (isDark) LClockColors.WarningDark else LClockColors.WarningLight
    LiquidCard(
        backdrop = backdrop,
        tintOverride = warningColor.copy(alpha = if (isDark) 0.18f else 0.14f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = LClockIcons.Warning,
                contentDescription = null,
                tint = warningColor,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(degradation.title, style = LClockTypography.BodyStrong, color = MaterialTheme.colorScheme.onSurface)
                Text(degradation.message, style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LiquidButton(
                onClick = onOpenSettings,
                backdrop = backdrop,
                variant = LiquidButtonVariant.CLEAR_GLASS,
            ) {
                Text("Fix", style = LClockTypography.Caption)
            }
        }
    }
}
