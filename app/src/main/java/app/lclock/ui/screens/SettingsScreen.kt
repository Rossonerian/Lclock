package app.lclock.ui.screens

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import app.lclock.BuildConfig
import app.lclock.alarm.AlarmScheduler
import app.lclock.data.ClockSettings
import app.lclock.data.DarkMode
import app.lclock.data.DefaultStartupPage
import app.lclock.data.GlassPresetChoice
import app.lclock.data.GlassTierChoice
import app.lclock.data.HourFormat
import app.lclock.data.MotionLevelChoice
import app.lclock.data.WeekStart
import app.lclock.data.WorldClockStyle
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidCard
import app.lclock.design.components.LiquidIconButton
import app.lclock.design.components.LiquidToggle
import app.lclock.design.glass.GlassAmbientBackground
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTypography
import app.lclock.design.theme.toLClockAccent
import app.lclock.ui.theme.Palette
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.shapes.RoundedRectangle

/**
 * Clean, progressive-disclosure V1 Settings screen.
 * Free of legacy Dynamic Island / Accessibility overlay / Play-update bloat.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: ClockSettings,
    debugOverlay: Boolean,
    onToggleDebugOverlay: (Boolean) -> Unit,
    onChange: ((ClockSettings) -> ClockSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val previewBackdrop = rememberLayerBackdrop()
    var showAdvancedGlass by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = LClockSpacing.md, vertical = LClockSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(LClockSpacing.md),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidIconButton(
                        onClick = onBack,
                        contentDescription = "Back",
                        backdrop = previewBackdrop,
                    ) {
                        Icon(LClockIcons.Back, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    Text("Settings", style = LClockTypography.SectionTitle)
                }
            }

            // 1. Liquid Glass & Appearance with live interactive preview
            item(key = "glass_appearance") {
                SettingsSection(title = "Liquid Glass & Appearance") {
                    // Live interactive preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(128.dp)
                            .clip(RoundedRectangle(LClockRadius.lg)),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().layerBackdrop(previewBackdrop)) {
                            GlassAmbientBackground(animate = true)
                        }
                        LiquidCard(
                            backdrop = previewBackdrop,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .padding(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(settings.theme.glassPreset.label, style = LClockTypography.BodyStrong)
                                    Text(
                                        "Tier: ${LocalGlassTier.current.label} · Motion: ${LocalMotionLevel.current.label}",
                                        style = LClockTypography.Caption,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                LiquidButton(
                                    onClick = {},
                                    backdrop = previewBackdrop,
                                    variant = LiquidButtonVariant.PRIMARY_TINTED,
                                ) {
                                    Text("Sample", style = LClockTypography.Caption)
                                }
                            }
                        }
                    }

                    Text("Glass preset", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPresetChoice.entries.forEach { preset ->
                            ChoicePill(
                                label = preset.label,
                                selected = settings.theme.glassPreset == preset,
                                onClick = { onChange { it.copy(theme = it.theme.copy(glassPreset = preset)) } },
                            )
                        }
                    }

                    Text("Theme", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkMode.entries.forEach { mode ->
                            ChoicePill(
                                label = mode.label,
                                selected = settings.theme.darkMode == mode,
                                onClick = { onChange { it.copy(theme = it.theme.copy(darkMode = mode)) } },
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Pure AMOLED black",
                        subtitle = "True #000000 background in dark mode",
                        checked = settings.theme.amoledBlack,
                        backdrop = previewBackdrop,
                        onCheckedChange = { v -> onChange { it.copy(theme = it.theme.copy(amoledBlack = v)) } },
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        SettingsSwitchRow(
                            title = "Dynamic wallpaper color",
                            subtitle = "Use Material You system accent",
                            checked = settings.theme.dynamicColor,
                            backdrop = previewBackdrop,
                            onCheckedChange = { v -> onChange { it.copy(theme = it.theme.copy(dynamicColor = v)) } },
                        )
                    }

                    if (!settings.theme.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        Text("Accent color", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(Palette.CONCEPT, Palette.FOREST, Palette.EMBER, Palette.CORAL, Palette.VIOLET).forEach { pal ->
                                val selected = settings.theme.palette == pal
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(pal.toLClockAccent().light)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        )
                                        .clickable { onChange { it.copy(theme = it.theme.copy(palette = pal)) } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(LClockIcons.Check, contentDescription = "Selected", tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { showAdvancedGlass = !showAdvancedGlass }) {
                            Text(if (showAdvancedGlass) "Hide advanced glass & motion" else "Advanced glass & motion")
                        }
                        TextButton(onClick = { onChange { it.resetAppearanceDefaults() } }) {
                            Text("Reset")
                        }
                    }

                    if (showAdvancedGlass) {
                        Text("Rendering tier", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTierChoice.entries.forEach { tier ->
                                ChoicePill(
                                    label = tier.label,
                                    selected = settings.theme.glassTierOverride == tier,
                                    onClick = { onChange { it.copy(theme = it.theme.copy(glassTierOverride = tier)) } },
                                )
                            }
                        }

                        Text("Motion level", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotionLevelChoice.entries.forEach { motion ->
                                ChoicePill(
                                    label = motion.label,
                                    selected = settings.theme.motionLevelOverride == motion,
                                    onClick = { onChange { it.copy(theme = it.theme.copy(motionLevelOverride = motion)) } },
                                )
                            }
                        }

                        SettingsSwitchRow(
                            title = "Glass debug overlay",
                            subtitle = "Show live tier and preset badge",
                            checked = debugOverlay,
                            backdrop = previewBackdrop,
                            onCheckedChange = onToggleDebugOverlay,
                        )
                    }
                }
            }

            // 2. Clock preferences
            item(key = "clock_prefs") {
                SettingsSection(title = "Clock") {
                    Text("Default style", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorldClockStyle.entries.forEach { style ->
                            ChoicePill(
                                label = style.label,
                                selected = settings.world.defaultStyle == style,
                                onClick = { onChange { it.copy(world = it.world.copy(defaultStyle = style)) } },
                            )
                        }
                    }

                    Text("Time format", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HourFormat.entries.forEach { fmt ->
                            ChoicePill(
                                label = fmt.label,
                                selected = settings.world.hourFormat == fmt,
                                onClick = { onChange { it.copy(world = it.world.copy(hourFormat = fmt)) } },
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Show seconds",
                        subtitle = "Updates every second when clock is visible",
                        checked = settings.world.showSeconds,
                        backdrop = previewBackdrop,
                        onCheckedChange = { v -> onChange { it.copy(world = it.world.copy(showSeconds = v)) } },
                    )

                    Text("Startup tab", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultStartupPage.entries.forEach { page ->
                            ChoicePill(
                                label = page.label,
                                selected = settings.defaultStartupPage == page,
                                onClick = { onChange { it.copy(defaultStartupPage = page) } },
                            )
                        }
                    }
                }
            }

            // 3. Alarms & Timers
            item(key = "alarm_timer_prefs") {
                SettingsSection(title = "Alarms & Timers") {
                    Text("Snooze length", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20).forEach { min ->
                            ChoicePill(
                                label = "$min min",
                                selected = settings.alarms.snoozeMinutes == min,
                                onClick = { onChange { it.copy(alarms = it.alarms.copy(snoozeMinutes = min)) } },
                            )
                        }
                    }

                    Text("Silence alarm after", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5 to "5 min", 10 to "10 min", 20 to "20 min", 0 to "Never").forEach { (min, label) ->
                            ChoicePill(
                                label = label,
                                selected = settings.alarms.silenceAfterMinutes == min,
                                onClick = { onChange { it.copy(alarms = it.alarms.copy(silenceAfterMinutes = min)) } },
                            )
                        }
                    }

                    Text("Start week on", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeekStart.entries.forEach { ws ->
                            ChoicePill(
                                label = ws.label,
                                selected = settings.alarms.weekStart == ws,
                                onClick = { onChange { it.copy(alarms = it.alarms.copy(weekStart = ws)) } },
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Timer vibration",
                        subtitle = "Vibrate when a timer finishes",
                        checked = settings.timers.vibrate,
                        backdrop = previewBackdrop,
                        onCheckedChange = { v -> onChange { it.copy(timers = it.timers.copy(vibrate = v)) } },
                    )
                }
            }

            // 4. Permissions & Diagnostics
            item(key = "permissions") {
                val exactOk = AlarmScheduler.canScheduleExact(context)
                val notifOk = NotificationManagerCompat.from(context).areNotificationsEnabled()
                val fsiOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    context.getSystemService(android.app.NotificationManager::class.java)?.canUseFullScreenIntent() ?: true
                } else true
                val packageUri = Uri.fromParts("package", context.packageName, null)

                SettingsSection(title = "Permissions & Diagnostics") {
                    PermissionRow("Exact alarms", exactOk) {
                        val i = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
                        } else {
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
                        }
                        runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    PermissionRow("Notifications", notifOk) {
                        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        PermissionRow("Full-screen alarms", fsiOk) {
                            val i = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri)
                            runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }
                    }
                }
            }

            // 5. About
            item(key = "about") {
                SettingsSection(title = "About") {
                    Text("Liquid Glass Clock (${BuildConfig.VERSION_NAME})", style = LClockTypography.BodyStrong)
                    Text(
                        "MIT License · Powered by Kyant Backdrop, Kyant Shapes, Phosphor Icons, and Reorderable.",
                        style = LClockTypography.Caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val shape = RoundedRectangle(LClockRadius.lg)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), shape)
            .padding(LClockSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = LClockTypography.BodyStrong, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = LClockTypography.Caption,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    backdrop: Backdrop,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = LClockTypography.BodyStrong)
            Text(subtitle, style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun PermissionRow(
    name: String,
    granted: Boolean,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(name, style = LClockTypography.BodyStrong)
            Text(
                text = if (granted) "Granted" else "Restricted",
                style = LClockTypography.Caption,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        TextButton(onClick = onOpen) {
            Text(if (granted) "Manage" else "Grant")
        }
    }
}
