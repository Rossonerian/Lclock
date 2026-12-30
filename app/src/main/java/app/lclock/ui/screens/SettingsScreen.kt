package app.lclock.ui.screens

import android.app.NotificationManager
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import app.lclock.BuildConfig
import app.lclock.alarm.AlarmScheduler
import app.lclock.data.ClockSettings
import app.lclock.data.DarkMode
import app.lclock.data.DefaultStartupPage
import app.lclock.data.HourFormat
import app.lclock.data.MotionLevelChoice
import app.lclock.data.WeekStart
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidIconButton
import app.lclock.design.components.LiquidToggle
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LocalIsDarkTheme
import app.lclock.design.theme.toLClockAccent
import app.lclock.ui.theme.Palette
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.RoundedRectangle

private enum class SettingsPicker {
    SNOOZE,
    SILENCE_AFTER,
    TIME_FORMAT,
    WEEK_START,
    STARTUP_TAB,
}

private val ACCENT_PALETTES = listOf(
    Palette.CONCEPT,
    Palette.FOREST,
    Palette.EMBER,
    Palette.CORAL,
    Palette.VIOLET,
)

private val MOTION_CHOICES = listOf(
    MotionLevelChoice.SYSTEM,
    MotionLevelChoice.REDUCED,
    MotionLevelChoice.MINIMAL,
)

@Composable
fun SettingsScreen(
    settings: ClockSettings,
    onChange: ((ClockSettings) -> ClockSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val backdrop = rememberLayerBackdrop()
    var activePicker by remember { mutableStateOf<SettingsPicker?>(null) }
    var confirmResetAll by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(MaterialTheme.colorScheme.background),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = LClockSpacing.md,
                end = LClockSpacing.md,
                top = LClockSpacing.md,
                bottom = LClockSpacing.section,
            ),
            verticalArrangement = Arrangement.spacedBy(LClockSpacing.sm),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidIconButton(
                        onClick = onBack,
                        contentDescription = "Back",
                        backdrop = backdrop,
                        size = 50.dp,
                    ) {
                        Icon(LClockIcons.Back, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            item(key = "look_heading") {
                Spacer(Modifier.height(4.dp))
                SectionHeading("Look")
            }

            item(key = "look_card") {
                SettingsCard {
                    SegmentedPreferenceRow(
                        title = "Theme",
                        options = DarkMode.entries,
                        selected = settings.theme.darkMode,
                        labelOf = { it.label },
                        onSelect = { mode -> onChange { it.copy(theme = it.theme.copy(darkMode = mode)) } },
                    )

                    SettingsDivider()

                    SettingsToggleRow(
                        title = "Black background in dark theme",
                        checked = settings.theme.amoledBlack,
                        backdrop = backdrop,
                        onCheckedChange = { v -> onChange { it.copy(theme = it.theme.copy(amoledBlack = v)) } },
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsDivider()
                        SettingsToggleRow(
                            title = "Dynamic wallpaper color",
                            subtitle = "Use Material You system accent",
                            checked = settings.theme.dynamicColor,
                            backdrop = backdrop,
                            onCheckedChange = { v -> onChange { it.copy(theme = it.theme.copy(dynamicColor = v)) } },
                        )
                    }

                    if (!settings.theme.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Accent",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                ACCENT_PALETTES.forEach { pal ->
                                    val accent = pal.toLClockAccent()
                                    val isSelected = settings.theme.palette == pal
                                    val swatchColor = if (isDark) accent.dark else accent.light
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .padding(4.dp)
                                            .border(
                                                width = 3.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape,
                                            )
                                            .clip(CircleShape)
                                            .semantics {
                                                selected = isSelected
                                                contentDescription = accent.label
                                            }
                                            .clickable(role = Role.RadioButton) {
                                                onChange { it.copy(theme = it.theme.copy(palette = pal)) }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsDivider()

                    val selectedMotion = if (settings.theme.motionLevelOverride in MOTION_CHOICES) {
                        settings.theme.motionLevelOverride
                    } else {
                        MotionLevelChoice.SYSTEM
                    }
                    SegmentedPreferenceRow(
                        title = "Motion",
                        options = MOTION_CHOICES,
                        selected = selectedMotion,
                        labelOf = { it.label },
                        onSelect = { motion ->
                            onChange { it.copy(theme = it.theme.copy(motionLevelOverride = motion)) }
                        },
                    )

                    SettingsDivider()

                    SettingsToggleRow(
                        title = "Reduce transparency",
                        subtitle = "Makes glass buttons and bars solid",
                        checked = settings.theme.reduceTransparency,
                        backdrop = backdrop,
                        minHeight = 76.dp,
                        onCheckedChange = { v ->
                            onChange { it.copy(theme = it.theme.copy(reduceTransparency = v)) }
                        },
                    )
                }
            }

            item(key = "alarms_timers_heading") {
                Spacer(Modifier.height(4.dp))
                SectionHeading("Alarms and timers")
            }

            item(key = "alarms_timers_card") {
                val silenceLabel = if (settings.alarms.silenceAfterMinutes == 0) {
                    "Never"
                } else {
                    "${settings.alarms.silenceAfterMinutes} min"
                }
                SettingsCard {
                    SettingsValueRow(
                        title = "Snooze length",
                        value = "${settings.alarms.snoozeMinutes} min",
                        onClick = { activePicker = SettingsPicker.SNOOZE },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        title = "Silence alarm after",
                        value = silenceLabel,
                        onClick = { activePicker = SettingsPicker.SILENCE_AFTER },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        title = "Time format",
                        value = settings.world.hourFormat.label,
                        onClick = { activePicker = SettingsPicker.TIME_FORMAT },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        title = "Start week on",
                        value = settings.alarms.weekStart.label,
                        onClick = { activePicker = SettingsPicker.WEEK_START },
                    )
                    SettingsDivider()
                    SettingsValueRow(
                        title = "Startup tab",
                        value = settings.defaultStartupPage.label,
                        onClick = { activePicker = SettingsPicker.STARTUP_TAB },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Show seconds",
                        subtitle = "Updates every second when clock is visible",
                        checked = settings.world.showSeconds,
                        backdrop = backdrop,
                        onCheckedChange = { v -> onChange { it.copy(world = it.world.copy(showSeconds = v)) } },
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        title = "Timer vibration",
                        subtitle = "Vibrate when a timer finishes",
                        checked = settings.timers.vibrate,
                        backdrop = backdrop,
                        onCheckedChange = { v -> onChange { it.copy(timers = it.timers.copy(vibrate = v)) } },
                    )
                }
            }

            item(key = "permissions_heading") {
                Spacer(Modifier.height(4.dp))
                SectionHeading("Permissions")
            }

            item(key = "permissions_card") {
                val exactOk = AlarmScheduler.canScheduleExact(context)
                val notifOk = NotificationManagerCompat.from(context).areNotificationsEnabled()
                val fsiOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() ?: true
                } else {
                    true
                }
                val packageUri = Uri.fromParts("package", context.packageName, null)

                SettingsCard {
                    PermissionStatusRow(
                        title = "Notifications",
                        allowed = notifOk,
                        offMessage = "Off. Alarms and timers cannot alert you.",
                        backdrop = backdrop,
                        onTurnOn = {
                            val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                    )
                    SettingsDivider()
                    PermissionStatusRow(
                        title = "Exact alarm times",
                        allowed = exactOk,
                        offMessage = "Off. Alarms may be delayed.",
                        backdrop = backdrop,
                        onTurnOn = {
                            val i = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
                            } else {
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
                            }
                            runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        SettingsDivider()
                        PermissionStatusRow(
                            title = "Full-screen alarms",
                            allowed = fsiOk,
                            offMessage = "Off. Alarms show as a small banner.",
                            backdrop = backdrop,
                            minHeight = 84.dp,
                            onTurnOn = {
                                val i = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
                                runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            },
                        )
                    }
                }
            }

            item(key = "about_heading") {
                Spacer(Modifier.height(4.dp))
                SectionHeading("About")
            }

            item(key = "about_card") {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "lclock (${BuildConfig.VERSION_NAME})",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "MIT License · Powered by Kyant Backdrop, Kyant Shapes, Phosphor Icons, and Reorderable.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onChange { it.resetAppearanceDefaults() } }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Reset appearance",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { confirmResetAll = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Reset all settings",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    when (activePicker) {
        SettingsPicker.SNOOZE -> PickerDialog(
            title = "Snooze length",
            options = listOf(5, 10, 15, 20),
            selected = settings.alarms.snoozeMinutes,
            labelOf = { "$it min" },
            onSelect = { min ->
                onChange { it.copy(alarms = it.alarms.copy(snoozeMinutes = min)) }
                activePicker = null
            },
            onDismiss = { activePicker = null },
        )
        SettingsPicker.SILENCE_AFTER -> PickerDialog(
            title = "Silence alarm after",
            options = listOf(5, 10, 20, 0),
            selected = settings.alarms.silenceAfterMinutes,
            labelOf = { if (it == 0) "Never" else "$it min" },
            onSelect = { min ->
                onChange { it.copy(alarms = it.alarms.copy(silenceAfterMinutes = min)) }
                activePicker = null
            },
            onDismiss = { activePicker = null },
        )
        SettingsPicker.TIME_FORMAT -> PickerDialog(
            title = "Time format",
            options = HourFormat.entries,
            selected = settings.world.hourFormat,
            labelOf = { it.label },
            onSelect = { fmt ->
                onChange { it.copy(world = it.world.copy(hourFormat = fmt)) }
                activePicker = null
            },
            onDismiss = { activePicker = null },
        )
        SettingsPicker.WEEK_START -> PickerDialog(
            title = "Start week on",
            options = WeekStart.entries,
            selected = settings.alarms.weekStart,
            labelOf = { it.label },
            onSelect = { ws ->
                onChange { it.copy(alarms = it.alarms.copy(weekStart = ws)) }
                activePicker = null
            },
            onDismiss = { activePicker = null },
        )
        SettingsPicker.STARTUP_TAB -> PickerDialog(
            title = "Startup tab",
            options = DefaultStartupPage.entries,
            selected = settings.defaultStartupPage,
            labelOf = { it.label },
            onSelect = { page ->
                onChange { it.copy(defaultStartupPage = page) }
                activePicker = null
            },
            onDismiss = { activePicker = null },
        )
        null -> Unit
    }

    if (confirmResetAll) {
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            title = { Text("Reset all settings?") },
            text = { Text("Appearance, alarm, timer, and world clock preferences will return to their defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onChange { it.resetAllDefaults() }
                        confirmResetAll = false
                    },
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetAll = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedRectangle(LClockRadius.xl)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface),
        content = content,
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun <T> SegmentedPreferenceRow(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedRectangle(LClockRadius.xl))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedRectangle(LClockRadius.lg))
                        .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .semantics { this.selected = isSelected }
                        .clickable(role = Role.RadioButton) { onSelect(option) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    backdrop: Backdrop,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    minHeight: Dp = 64.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        LiquidToggle(
            selected = { checked },
            onSelect = onCheckedChange,
            backdrop = backdrop,
            label = title,
        )
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = LClockIcons.Forward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    allowed: Boolean,
    offMessage: String,
    backdrop: Backdrop,
    onTurnOn: () -> Unit,
    minHeight: Dp = 64.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!allowed) {
                Text(
                    text = offMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        if (allowed) {
            Text(
                text = "Allowed",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LiquidButton(
                onClick = onTurnOn,
                backdrop = backdrop,
                variant = LiquidButtonVariant.PRIMARY_TINTED,
            ) {
                Text(
                    text = "Turn on",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun <T> PickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.RadioButton) { onSelect(option) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
