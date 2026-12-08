package app.lclock.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import app.lclock.core.clockFormat
import app.lclock.data.formatPresetLabel
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.components.LiquidCard
import app.lclock.design.theme.LClockColors
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTypography
import app.lclock.design.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import java.time.Duration

/**
 * Concurrent Timers screen: shows active/paused/finished timer cards when timers exist,
 * or a clean keypad + quick-start presets when empty. Additional timers can be added via `+`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimersScreen(
    timers: List<ClockTimer>,
    draftDuration: Duration,
    presets: List<Int>,
    backdrop: Backdrop,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onResetDraft: () -> Unit,
    onStartDraft: () -> Unit,
    onPreset: (Int) -> Unit,
    onPauseResume: (Long) -> Unit,
    onAddMinute: (Long) -> Unit,
    onReset: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasRunning = timers.any { it.state == TimerState.RUNNING }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(hasRunning, isResumed) {
        if (!hasRunning || !isResumed) return@LaunchedEffect
        while (true) {
            withFrameMillis {
                nowElapsed = SystemClock.elapsedRealtime()
            }
        }
    }

    if (timers.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(
                    top = topContentPadding,
                    bottom = bottomContentPadding,
                    start = LClockSpacing.md,
                    end = LClockSpacing.md,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(8.dp))

            Text(
                text = formatDraftDuration(draftDuration),
                style = LClockTypography.HeroDisplay,
                color = if (draftDuration.isZero) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
            )

            // Quick presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { seconds ->
                    LiquidButton(
                        onClick = { onPreset(seconds) },
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.CLEAR_GLASS,
                    ) {
                        Text(formatPresetLabel(seconds), style = LClockTypography.Caption)
                    }
                }
            }

            // Keypad
            TimerKeypad(
                onDigit = onDigit,
                onBackspace = onBackspace,
                onClear = onResetDraft,
            )

            // Primary Start CTA
            LiquidButton(
                onClick = onStartDraft,
                backdrop = backdrop,
                enabled = !draftDuration.isZero,
                variant = LiquidButtonVariant.PRIMARY_TINTED,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Icon(LClockIcons.PlayFill, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Start Timer", style = LClockTypography.BodyStrong)
            }
        }
    } else {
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
            items(timers, key = { it.id }) { timer ->
                ConcurrentTimerCard(
                    timer = timer,
                    nowElapsed = nowElapsed,
                    backdrop = backdrop,
                    onPauseResume = { onPauseResume(timer.id) },
                    onAddMinute = { onAddMinute(timer.id) },
                    onReset = { onReset(timer.id) },
                    onCancel = { onCancel(timer.id) },
                )
            }
        }
    }
}

@Composable
private fun ConcurrentTimerCard(
    timer: ClockTimer,
    nowElapsed: Long,
    backdrop: Backdrop,
    onPauseResume: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val remaining = timer.remaining(nowElapsed)
    val fraction = timer.fractionLeft(nowElapsed)
    val isFinished = timer.state == TimerState.FINISHED
    val isRunning = timer.state == TimerState.RUNNING
    val shape = RoundedRectangle(LClockRadius.lg)
    val accent = if (isFinished) {
        if (isDark) LClockColors.WarningDark else LClockColors.WarningLight
    } else {
        MaterialTheme.colorScheme.primary
    }

    if (isFinished) {
        LiquidCard(
            backdrop = backdrop,
            tintOverride = accent.copy(alpha = if (isDark) 0.22f else 0.16f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(timer.label.ifBlank { "Timer" }, style = LClockTypography.BodyStrong)
                        Text("Time's up", style = LClockTypography.DisplayLarge, color = accent)
                    }
                    LiquidButton(
                        onClick = onAddMinute,
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.CLEAR_GLASS,
                    ) {
                        Text("+1 min", style = LClockTypography.Caption)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidButton(
                        onClick = onCancel,
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.PRIMARY_TINTED,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Dismiss", style = LClockTypography.BodyStrong)
                    }
                    LiquidButton(
                        onClick = onReset,
                        backdrop = backdrop,
                        variant = LiquidButtonVariant.CLEAR_GLASS,
                    ) {
                        Text("Reset", style = LClockTypography.BodyStrong)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Geometric progress ring (clean, no wavy M3E distortion)
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    style = LClockTypography.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = timer.label.ifBlank { "Timer" },
                    style = LClockTypography.BodyStrong,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = remaining.clockFormat(withHours = timer.total.toHours() > 0),
                    style = LClockTypography.DisplayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${timer.total.clockFormat(withHours = timer.total.toHours() > 0)} total · ${if (isRunning) "Running" else "Paused"}",
                    style = LClockTypography.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LiquidButton(
                onClick = onAddMinute,
                backdrop = backdrop,
                variant = LiquidButtonVariant.CLEAR_GLASS,
            ) {
                Text("+1m", style = LClockTypography.Caption)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidButton(
                onClick = onPauseResume,
                backdrop = backdrop,
                variant = LiquidButtonVariant.PRIMARY_TINTED,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (isRunning) LClockIcons.PauseFill else LClockIcons.PlayFill,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(if (isRunning) "Pause" else "Resume", style = LClockTypography.BodyStrong)
            }
            LiquidButton(
                onClick = onCancel,
                backdrop = backdrop,
                variant = LiquidButtonVariant.CLEAR_GLASS,
            ) {
                Icon(LClockIcons.Close, contentDescription = "Cancel timer", modifier = Modifier.size(16.dp))
                Text("Cancel", style = LClockTypography.BodyStrong)
            }
        }
    }
}

@Composable
internal fun TimerKeypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { d ->
                    KeypadButton(label = d.toString(), onClick = { onDigit(d) })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 58.dp)
                    .clip(Capsule())
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .clickable(onClick = onClear)
                    .semantics { contentDescription = "Clear" },
                contentAlignment = Alignment.Center,
            ) {
                Text("C", style = LClockTypography.SectionTitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            KeypadButton(label = "0", onClick = { onDigit('0') })
            IconButton(
                onClick = onBackspace,
                modifier = Modifier
                    .size(width = 76.dp, height = 58.dp)
                    .clip(Capsule())
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .semantics { contentDescription = "Backspace" },
            ) {
                Icon(LClockIcons.Backspace, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun KeypadButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 58.dp)
            .clip(Capsule())
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), Capsule())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = LClockTypography.SectionTitle, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatDraftDuration(d: Duration): String {
    val total = d.seconds.coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return "%02d:%02d:%02d".format(h, m, s)
}
