package app.lclock.ui.screens

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lclock.core.Lap
import app.lclock.core.Stopwatch
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionTokens
import app.lclock.design.motion.motionTween
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockTypography
import app.lclock.ui.responsive.LocalAppWindowSizeInfo
import app.lclock.ui.responsive.TwoPaneLayout
import com.kyant.backdrop.Backdrop
import java.time.Duration

/**
 * Precision Stopwatch with frame-aligned updates only when visible, resumed, and running;
 * read exclusively by the hero digits and the active lap row.
 */
@Composable
fun StopwatchScreen(
    stopwatch: Stopwatch,
    isVisible: Boolean,
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val nowElapsedState = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(stopwatch.running, isVisible, isResumed) {
        if (!stopwatch.running || !isVisible || !isResumed) return@LaunchedEffect
        nowElapsedState.longValue = SystemClock.elapsedRealtime()
        while (true) {
            withFrameMillis {
                nowElapsedState.longValue = SystemClock.elapsedRealtime()
            }
        }
    }

    val hasProgress = stopwatch.running ||
        stopwatch.accumulated > Duration.ZERO ||
        stopwatch.laps.isNotEmpty()
    val extremes = remember(stopwatch.laps) { computeLapExtremes(stopwatch.laps) }
    val windowSizeInfo = LocalAppWindowSizeInfo.current

    if (windowSizeInfo.isExpanded) {
        TwoPaneLayout(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = bottomContentPadding),
            contentPaddingDp = 0.dp,
            paneSpacing = 16.dp,
            leftPane = {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StopwatchTitleRow()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (stopwatch.recoveredFromReboot) {
                                RebootPausedBanner()
                            }
                            StopwatchDigits(
                                stopwatch = stopwatch,
                                nowElapsedProvider = { nowElapsedState.longValue },
                            )
                        }
                    }
                    StopwatchControls(
                        running = stopwatch.running,
                        hasProgress = hasProgress,
                        onToggle = onToggle,
                        onLap = onLap,
                        onReset = onReset,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            },
            rightPane = {
                if (!hasProgress) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 60.dp, start = 8.dp, end = 16.dp, bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Tap Lap while running to record splits",
                            style = LClockTypography.Body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 60.dp, bottom = 12.dp, start = 8.dp, end = 16.dp),
                    ) {
                        lapCardItems(
                            stopwatch = stopwatch,
                            extremes = extremes,
                            nowElapsedProvider = { nowElapsedState.longValue },
                            horizontalPadding = 0.dp,
                        )
                    }
                }
            },
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = bottomContentPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                item(key = "title") {
                    StopwatchTitleRow()
                }
                if (stopwatch.recoveredFromReboot) {
                    item(key = "reboot_banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            RebootPausedBanner()
                        }
                    }
                }
                item(key = "digits") {
                    StopwatchDigits(
                        stopwatch = stopwatch,
                        nowElapsedProvider = { nowElapsedState.longValue },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 40.dp),
                    )
                }
                if (hasProgress) {
                    lapCardItems(
                        stopwatch = stopwatch,
                        extremes = extremes,
                        nowElapsedProvider = { nowElapsedState.longValue },
                        horizontalPadding = 16.dp,
                    )
                }
            }

            StopwatchControls(
                running = stopwatch.running,
                hasProgress = hasProgress,
                onToggle = onToggle,
                onLap = onLap,
                onReset = onReset,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun StopwatchTitleRow(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(start = 24.dp, end = 72.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = "Stopwatch",
            style = LClockTypography.SectionTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun RebootPausedBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = LClockIcons.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "Paused after device reboot",
            style = LClockTypography.Caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StopwatchDigits(
    stopwatch: Stopwatch,
    nowElapsedProvider: () -> Long,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val baseStyle = LClockTypography.HeroDisplay.copy(
        fontSize = 84.sp,
        lineHeight = 84.sp,
        letterSpacing = (-3).sp,
        fontFeatureSettings = "tnum",
    )

    val elapsed = if (stopwatch.running) {
        stopwatch.elapsed(nowElapsedProvider())
    } else {
        stopwatch.accumulated
    }
    val formatted = formatStopwatchDuration(elapsed)
    val spokenDescription = formatStopwatchContentDescription(elapsed)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val fittedFontSize = remember(constraints.maxWidth, density.fontScale, baseStyle) {
            var fontSize = 84.sp
            val maxPx = constraints.maxWidth
            if (maxPx > 0) {
                val measured = textMeasurer.measure(
                    text = "88:88.88",
                    style = baseStyle.copy(fontSize = fontSize, lineHeight = fontSize),
                    maxLines = 1,
                    softWrap = false,
                )
                if (measured.size.width > maxPx) {
                    val ratio = (maxPx.toFloat() / measured.size.width.toFloat()) * 0.96f
                    fontSize = (fontSize.value * ratio).coerceAtLeast(16f).sp
                    repeat(2) {
                        val check = textMeasurer.measure(
                            text = "88:88.88",
                            style = baseStyle.copy(fontSize = fontSize, lineHeight = fontSize),
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (check.size.width > maxPx) {
                            fontSize = (fontSize.value * 0.94f).coerceAtLeast(16f).sp
                        }
                    }
                }
            }
            fontSize
        }

        Text(
            text = formatted,
            style = baseStyle.copy(fontSize = fittedFontSize, lineHeight = fittedFontSize),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.semantics {
                contentDescription = spokenDescription
            },
        )
    }
}

private fun LazyListScope.lapCardItems(
    stopwatch: Stopwatch,
    extremes: LapExtremes,
    nowElapsedProvider: () -> Long,
    horizontalPadding: Dp,
) {
    item(key = "current_lap") {
        CurrentLapRow(
            stopwatch = stopwatch,
            nowElapsedProvider = nowElapsedProvider,
            hasCompletedLaps = stopwatch.laps.isNotEmpty(),
            modifier = Modifier.padding(horizontal = horizontalPadding),
        )
    }
    itemsIndexed(
        items = stopwatch.laps,
        key = { _, lap -> lap.index },
    ) { index, lap ->
        CompletedLapRow(
            lap = lap,
            tag = extremes.tagFor(lap.index),
            isLast = index == stopwatch.laps.lastIndex,
            modifier = Modifier.padding(horizontal = horizontalPadding),
        )
    }
}

@Composable
private fun CurrentLapRow(
    stopwatch: Stopwatch,
    nowElapsedProvider: () -> Long,
    hasCompletedLaps: Boolean,
    modifier: Modifier = Modifier,
) {
    val totalElapsed = if (stopwatch.running) {
        stopwatch.elapsed(nowElapsedProvider())
    } else {
        stopwatch.accumulated
    }
    val lapElapsed = currentLapElapsed(totalElapsed, stopwatch.laps)
    val shape = if (hasCompletedLaps) {
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    } else {
        RoundedCornerShape(28.dp)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Lap ${stopwatch.laps.size + 1}",
            style = LClockTypography.BodyStrong,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = formatStopwatchDuration(lapElapsed),
            style = LClockTypography.SectionTitle.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CompletedLapRow(
    lap: Lap,
    tag: LapTag?,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = if (isLast) {
        RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    } else {
        RectangleShape
    }
    val tagColor = when (tag) {
        LapTag.FASTEST -> MaterialTheme.colorScheme.primary
        LapTag.SLOWEST -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            thickness = 1.dp,
        )
        val isLargeText = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.3f
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLargeText) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Lap ${lap.index}",
                        style = LClockTypography.Body,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (tag != null) {
                        Text(
                            text = tag.label,
                            style = LClockTypography.Body.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = tagColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            } else {
                Text(
                    text = "Lap ${lap.index}",
                    style = LClockTypography.Body,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.widthIn(min = 72.dp),
                )
                Text(
                    text = tag?.label.orEmpty(),
                    style = LClockTypography.Body.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = tagColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
            }
            Text(
                text = formatStopwatchDuration(lap.split),
                style = LClockTypography.SectionTitle.copy(
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StopwatchControls(
    running: Boolean,
    hasProgress: Boolean,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionLevel = LocalMotionLevel.current
    val primaryContainerColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = motionTween(MotionTokens.TweenShort, motionLevel),
        label = "primaryButtonColor",
    )

    val secondaryLabel = if (!running && hasProgress) "Reset" else "Lap"
    val primaryLabel = when {
        running -> "Stop"
        hasProgress -> "Resume"
        else -> "Start"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = if (running) onLap else onReset,
            enabled = hasProgress,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                disabledContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 72.dp),
        ) {
            Text(
                text = secondaryLabel,
                style = LClockTypography.SectionTitle,
                maxLines = 1,
            )
        }

        Button(
            onClick = onToggle,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primaryContainerColor,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .weight(2f)
                .heightIn(min = 72.dp),
        ) {
            Text(
                text = primaryLabel,
                style = LClockTypography.SectionTitle,
                maxLines = 1,
            )
        }
    }
}
