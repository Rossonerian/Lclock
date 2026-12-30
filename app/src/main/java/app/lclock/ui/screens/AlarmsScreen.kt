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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.lclock.alarm.AlarmScheduler
import app.lclock.core.Alarm
import app.lclock.core.humanUntil
import app.lclock.data.WeekStart
import app.lclock.design.components.LiquidToggle
import app.lclock.design.theme.LClockColors
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockTypography
import app.lclock.design.theme.LocalIsDarkTheme
import app.lclock.ui.rememberSystem24HourFormat
import app.lclock.ui.rememberWallTicker
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.DotsThreeVertical
import com.kyant.backdrop.Backdrop
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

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
 * Alarms tab: scrolling title, live minute-updated next-ring summary, solid degraded-permission
 * banner when needed, and solid alarm cards with overflow Edit/Delete menu.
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
    val locale = LocalConfiguration.current.locales[0]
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
    val summary = remember(alarms, nowZoned, use24h, locale) {
        buildAlarmSummary(alarms, nowZoned, use24h, locale)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 24.dp, end = 72.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "Alarms",
                    style = LClockTypography.SectionTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        item(key = "summary") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = summary.lead,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 18.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AutoShrinkSingleLineText(
                    text = summary.big,
                    style = LClockTypography.DisplayLarge.copy(
                        fontSize = 50.sp,
                        lineHeight = 54.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1.5).sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    minFontSize = 24.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = summary.next,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (degradation != null) {
            item(key = "degradation_banner") {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AlarmDegradedBanner(
                        degradation = degradation,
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
                    Button(
                        onClick = onAddAlarm,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Add alarm", style = LClockTypography.BodyStrong)
                    }
                }
            }
        } else {
            items(alarms, key = { it.id }) { alarm ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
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
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(28.dp)
    val pattern = if (use24h) "HH:mm" else "h:mm"
    val formattedTime = alarm.time.format(DateTimeFormatter.ofPattern(pattern, locale))
    val meridiem = if (use24h) null else alarm.time.format(DateTimeFormatter.ofPattern("a", locale))
    val nextFire = remember(alarm, nowZoned) { alarm.nextFire(nowZoned) }
    val countdown = nextFire?.let { "in ${humanUntil(nowZoned, it)}" }
    val scheduleText = alarm.repeatLabel(nowZoned.toLocalDate())
    val subtitleText = if (alarm.label.isNotBlank()) {
        "${alarm.label} · $scheduleText"
    } else {
        scheduleText
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 108.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onEdit)
            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 16.dp)
            .alpha(if (alarm.enabled) 1f else 0.72f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AutoShrinkSingleLineText(
                    text = formattedTime,
                    style = LClockTypography.AlarmTime.copy(
                        fontSize = 44.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (alarm.enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    minFontSize = 24.sp,
                )
                if (meridiem != null) {
                    Text(
                        text = meridiem,
                        style = LClockTypography.BodyStrong.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            Text(
                text = subtitleText,
                style = LClockTypography.Body.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (alarm.snoozedUntilMillis != null && countdown != null) {
                Text(
                    text = "Snoozed · $countdown",
                    style = LClockTypography.Caption.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LiquidToggle(
                selected = { alarm.enabled },
                onSelect = { onToggle() },
                backdrop = backdrop,
                label = "Toggle alarm ${alarm.label.ifBlank { formattedTime }}",
            )
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = PhosphorIcons.Regular.DotsThreeVertical,
                        contentDescription = "More options for ${alarm.label.ifBlank { formattedTime }}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit", style = LClockTypography.Body) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Delete",
                                style = LClockTypography.Body,
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmDegradedBanner(
    degradation: AlarmDegradationInfo,
    onOpenSettings: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val warningColor = if (isDark) LClockColors.WarningDark else LClockColors.WarningLight
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, warningColor.copy(alpha = 0.45f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
        FilledTonalButton(
            onClick = onOpenSettings,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Fix", style = LClockTypography.BodyStrong)
        }
    }
}

@Composable
private fun AutoShrinkSingleLineText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 20.sp,
) {
    var fontSize by remember(text, style) { mutableStateOf(style.fontSize) }
    Text(
        text = text,
        style = style.copy(fontSize = fontSize),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if ((result.didOverflowWidth || result.isLineEllipsized(0)) && fontSize > minFontSize) {
                fontSize = (fontSize.value * 0.9f).coerceAtLeast(minFontSize.value).sp
            }
        },
        modifier = modifier,
    )
}
