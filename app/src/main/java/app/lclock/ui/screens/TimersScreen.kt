package app.lclock.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lclock.core.ClockTimer
import app.lclock.core.TimerState
import app.lclock.core.clockFormat
import app.lclock.core.nextExpiring
import app.lclock.data.formatPresetLabel
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.responsive.LocalAppWindowSizeInfo
import app.lclock.ui.responsive.TwoPaneLayout
import com.kyant.backdrop.Backdrop
import java.time.Duration

/**
 * Timers screen: shows the NewTimer keypad + presets when empty, or the summary,
 * active/paused/finished timer cards, and Quick start presets when timers exist.
 * On expanded windows, shows the keypad on the left and timer cards on the right.
 */
@Suppress("UNUSED_PARAMETER")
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
    onStartPreset: (Int) -> Unit = onPreset,
    modifier: Modifier = Modifier,
) {
    val hasRunning = timers.any { it.state == TimerState.RUNNING }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val nowElapsedState = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(hasRunning, isResumed) {
        if (!hasRunning || !isResumed) return@LaunchedEffect
        while (true) {
            withFrameMillis {
                nowElapsedState.longValue = SystemClock.elapsedRealtime()
            }
        }
    }

    val nowElapsedProvider: () -> Long = remember(nowElapsedState) {
        { nowElapsedState.longValue }
    }
    val windowSizeInfo = LocalAppWindowSizeInfo.current

    if (windowSizeInfo.isExpanded) {
        TwoPaneLayout(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPaddingDp = 16.dp,
            paneSpacing = 24.dp,
            leftPane = {
                NewTimerPane(
                    draftDuration = draftDuration,
                    presets = presets,
                    bottomContentPadding = bottomContentPadding,
                    showTitle = true,
                    onDigit = onDigit,
                    onBackspace = onBackspace,
                    onResetDraft = onResetDraft,
                    onStartDraft = onStartDraft,
                    onPreset = onPreset,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            rightPane = {
                if (timers.isEmpty()) {
                    EmptyTimersRightPane(
                        bottomContentPadding = bottomContentPadding,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    ActiveTimersPane(
                        timers = timers,
                        presets = presets,
                        nowElapsedProvider = nowElapsedProvider,
                        bottomContentPadding = bottomContentPadding,
                        showTitle = false,
                        onPauseResume = onPauseResume,
                        onAddMinute = onAddMinute,
                        onReset = onReset,
                        onCancel = onCancel,
                        onStartPreset = onStartPreset,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            },
        )
    } else if (timers.isEmpty()) {
        NewTimerPane(
            draftDuration = draftDuration,
            presets = presets,
            bottomContentPadding = bottomContentPadding,
            showTitle = true,
            onDigit = onDigit,
            onBackspace = onBackspace,
            onResetDraft = onResetDraft,
            onStartDraft = onStartDraft,
            onPreset = onPreset,
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        )
    } else {
        ActiveTimersPane(
            timers = timers,
            presets = presets,
            nowElapsedProvider = nowElapsedProvider,
            bottomContentPadding = bottomContentPadding,
            showTitle = true,
            onPauseResume = onPauseResume,
            onAddMinute = onAddMinute,
            onReset = onReset,
            onCancel = onCancel,
            onStartPreset = onStartPreset,
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        )
    }
}

@Composable
private fun TimersScreenTitle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(start = 24.dp, end = 72.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = "Timers",
            style = LClockTypography.SectionTitle,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun NewTimerPane(
    draftDuration: Duration,
    presets: List<Int>,
    bottomContentPadding: Dp,
    showTitle: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onResetDraft: () -> Unit,
    onStartDraft: () -> Unit,
    onPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomContentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showTitle) {
            TimersScreenTitle()
            Spacer(Modifier.height(24.dp))
        } else {
            Spacer(Modifier.height(16.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DraftTimeDisplay(duration = draftDuration)

            Spacer(Modifier.height(24.dp))

            DraftPresetGrid(
                presets = presets,
                onPreset = onPreset,
            )

            Spacer(Modifier.height(28.dp))

            TimerKeypad(
                onDigit = onDigit,
                onBackspace = onBackspace,
                onClear = onResetDraft,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(24.dp))

            StartTimerButton(
                enabled = !draftDuration.isZero,
                onClick = onStartDraft,
            )
        }
    }
}

@Composable
private fun EmptyTimersRightPane(
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(bottom = bottomContentPadding, top = 52.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "No active timers",
                style = LClockTypography.SectionTitle,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Enter a duration or pick a preset on the left to begin.",
                style = LClockTypography.Body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActiveTimersPane(
    timers: List<ClockTimer>,
    presets: List<Int>,
    nowElapsedProvider: () -> Long,
    bottomContentPadding: Dp,
    showTitle: Boolean,
    onPauseResume: (Long) -> Unit,
    onAddMinute: (Long) -> Unit,
    onReset: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onStartPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val orderedTimers = remember(timers) {
        orderTimers(timers, SystemClock.elapsedRealtime())
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showTitle) {
            item(key = "title") {
                TimersScreenTitle()
            }
        }

        item(key = "summary") {
            TimerSummaryHeader(
                timers = timers,
                nowElapsedProvider = nowElapsedProvider,
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = if (showTitle) 20.dp else 16.dp,
                    bottom = 28.dp,
                ),
            )
        }

        items(orderedTimers, key = { it.id }) { timer ->
            TimerCard(
                timer = timer,
                nowElapsedProvider = nowElapsedProvider,
                onPauseResume = { onPauseResume(timer.id) },
                onAddMinute = { onAddMinute(timer.id) },
                onReset = { onReset(timer.id) },
                onCancel = { onCancel(timer.id) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        if (presets.isNotEmpty()) {
            item(key = "quick_start_header") {
                Text(
                    text = "Quick start",
                    style = LClockTypography.SectionTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                )
            }
            item(key = "quick_start_grid") {
                QuickStartPresetsGrid(
                    presets = presets,
                    onStartPreset = onStartPreset,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun TimerSummaryHeader(
    timers: List<ClockTimer>,
    nowElapsedProvider: () -> Long,
    modifier: Modifier = Modifier,
) {
    val staticSummary = remember(timers) {
        summarizeTimers(timers, SystemClock.elapsedRealtime())
    }
    val nextRunning = remember(timers) {
        timers.nextExpiring(SystemClock.elapsedRealtime())
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = staticSummary.lead,
            style = LClockTypography.Body.copy(fontSize = 18.sp, lineHeight = 24.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (staticSummary.isRunning && nextRunning != null) {
            TimerSummaryDigits(
                timer = nextRunning,
                nowElapsedProvider = nowElapsedProvider,
            )
        } else {
            AutoShrinkText(
                text = staticSummary.big,
                style = LClockTypography.HeroDisplay.copy(
                    fontSize = 72.sp,
                    lineHeight = 76.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-2.5).sp,
                ),
                color = if (staticSummary.isFinished) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
            )
        }
    }
}

@Composable
private fun TimerSummaryDigits(
    timer: ClockTimer,
    nowElapsedProvider: () -> Long,
) {
    val formatted by remember(timer, nowElapsedProvider) {
        derivedStateOf {
            val remaining = timer.remaining(nowElapsedProvider())
            remaining.clockFormat(withHours = remaining.toHours() > 0)
        }
    }
    AutoShrinkText(
        text = formatted,
        style = LClockTypography.HeroDisplay.copy(
            fontSize = 72.sp,
            lineHeight = 76.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-2.5).sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun TimerCard(
    timer: ClockTimer,
    nowElapsedProvider: () -> Long,
    onPauseResume: () -> Unit,
    onAddMinute: () -> Unit,
    onReset: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFinished = timer.state == TimerState.FINISHED
    val isRunning = timer.state == TimerState.RUNNING
    val isPaused = timer.state == TimerState.PAUSED
    val timerName = timer.label.ifBlank { "Timer" }
    val totalLabel = "of ${timer.total.clockFormat(withHours = timer.total.toHours() > 0)}"
    val accent = if (isFinished) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TimerProgressRingButton(
            timer = timer,
            timerName = timerName,
            accent = accent,
            trackColor = trackColor,
            nowElapsedProvider = nowElapsedProvider,
            onClick = if (isFinished) onReset else onPauseResume,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = timerName,
                    style = LClockTypography.BodyStrong.copy(fontSize = 18.sp, lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = totalLabel,
                    style = LClockTypography.Caption.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            val isLargeText = LocalDensity.current.fontScale >= 1.3f
            val buttonsContent: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isPaused || isFinished) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(role = Role.Button, onClick = onReset)
                                .semantics { contentDescription = "Reset $timerName" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = LClockIcons.Reset,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable(role = Role.Button, onClick = onAddMinute)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+1 min",
                            style = LClockTypography.BodyStrong.copy(fontSize = 15.sp, lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(role = Role.Button, onClick = onCancel)
                            .semantics { contentDescription = "Cancel $timerName" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = LClockIcons.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (isLargeText) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimerCardDigits(
                        timer = timer,
                        color = if (isFinished) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        nowElapsedProvider = nowElapsedProvider,
                    )
                    buttonsContent()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        TimerCardDigits(
                            timer = timer,
                            color = if (isFinished) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            nowElapsedProvider = nowElapsedProvider,
                        )
                    }
                    buttonsContent()
                }
            }
        }
    }
}

@Composable
private fun TimerProgressRingButton(
    timer: ClockTimer,
    timerName: String,
    accent: Color,
    trackColor: Color,
    nowElapsedProvider: () -> Long,
    onClick: () -> Unit,
) {
    val isRunning = timer.state == TimerState.RUNNING
    val isFinished = timer.state == TimerState.FINISHED
    val actionDesc = when {
        isFinished -> "Reset $timerName"
        isRunning -> "Pause $timerName"
        else -> "Resume $timerName"
    }
    val icon = when {
        isFinished -> LClockIcons.Reset
        isRunning -> LClockIcons.PauseFill
        else -> LClockIcons.PlayFill
    }

    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = actionDesc },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val fraction = timer.fractionLeft(nowElapsedProvider())
            val stroke = 6.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            if (fraction > 0f) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun TimerCardDigits(
    timer: ClockTimer,
    color: Color,
    nowElapsedProvider: () -> Long,
) {
    val formatted by remember(timer, nowElapsedProvider) {
        derivedStateOf {
            if (timer.state == TimerState.FINISHED) {
                "0:00"
            } else {
                val remaining = timer.remaining(nowElapsedProvider())
                remaining.clockFormat(withHours = timer.total.toHours() > 0)
            }
        }
    }

    AutoShrinkText(
        text = formatted,
        style = LClockTypography.AlarmTime.copy(
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-1).sp,
        ),
        color = color,
    )
}

/** Four presets fit side by side up to about 115% text size; larger text gets two per row. */
internal fun presetColumns(fontScale: Float): Int = if (fontScale > 1.15f) 2 else 4

@Composable
private fun QuickStartPresetsGrid(
    presets: List<Int>,
    onStartPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = presetColumns(LocalDensity.current.fontScale)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        presets.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { seconds ->
                    val label = formatPresetLabel(seconds)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable(role = Role.Button, onClick = { onStartPreset(seconds) })
                            .padding(horizontal = 6.dp, vertical = 12.dp)
                            .semantics { contentDescription = "Start $label timer" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (seconds >= 60 && seconds % 60 == 0 && seconds < 3600) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold)) {
                                        append("${seconds / 60}")
                                    }
                                    withStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal)) {
                                        append(" min")
                                    }
                                },
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = LClockTypography.Body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = label,
                                style = LClockTypography.BodyStrong,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DraftPresetGrid(
    presets: List<Int>,
    onPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = presetColumns(LocalDensity.current.fontScale)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        presets.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { seconds ->
                    val label = formatPresetLabel(seconds)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(role = Role.Button, onClick = { onPreset(seconds) })
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = LClockTypography.BodyStrong,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun DraftTimeDisplay(
    duration: Duration,
    modifier: Modifier = Modifier,
) {
    val (h, m, s) = formatDraftParts(duration)
    val digitColor = if (duration.isZero) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val unitColor = MaterialTheme.colorScheme.onSurfaceVariant
    val fontScale = LocalConfiguration.current.fontScale
    var scale by remember(h, m, s, fontScale) { mutableFloatStateOf(1f) }

    val text = buildAnnotatedString {
        val digitStyle = SpanStyle(
            fontSize = (72f * scale).sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-2f * scale).sp,
            color = digitColor,
            fontFeatureSettings = "tnum",
        )
        val unitStyle = SpanStyle(
            fontSize = (20f * scale).sp,
            fontWeight = FontWeight.Normal,
            color = unitColor,
            fontFeatureSettings = "tnum",
        )
        withStyle(digitStyle) { append(h) }
        withStyle(unitStyle) { append("h  ") }
        withStyle(digitStyle) { append(m) }
        withStyle(unitStyle) { append("m  ") }
        withStyle(digitStyle) { append(s) }
        withStyle(unitStyle) { append("s") }
    }

    Text(
        text = text,
        style = LClockTypography.HeroDisplay.copy(
            fontSize = (72f * scale).sp,
            lineHeight = (76f * scale).sp,
        ),
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if ((result.didOverflowWidth || result.isLineEllipsized(0)) && scale > 0.35f) {
                scale *= 0.9f
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun StartTimerButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val ink = if (enabled) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Start",
            style = LClockTypography.SectionTitle,
            color = ink,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TimerKeypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { d ->
                    KeypadButton(
                        label = d.toString(),
                        onClick = { onDigit(d) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KeypadButton(
                label = "00",
                onClick = {
                    onDigit('0')
                    onDigit('0')
                },
                modifier = Modifier.weight(1f),
            )
            KeypadButton(
                label = "0",
                onClick = { onDigit('0') },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = onBackspace,
                        onLongClick = onClear,
                    )
                    .semantics { contentDescription = "Delete last digit" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = LClockIcons.Backspace,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = LClockTypography.SectionTitle.copy(
                fontSize = 28.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AutoShrinkText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalConfiguration.current.fontScale
    var scale by remember(text, style.fontSize, fontScale) { mutableFloatStateOf(1f) }
    Text(
        text = text,
        style = style.copy(
            fontSize = style.fontSize * scale,
            lineHeight = style.lineHeight * scale,
        ),
        color = color,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if ((result.didOverflowWidth || result.isLineEllipsized(0)) && scale > 0.35f) {
                scale *= 0.9f
            }
        },
        modifier = modifier,
    )
}
