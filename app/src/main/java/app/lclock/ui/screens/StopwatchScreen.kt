package app.lclock.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lclock.core.Stopwatch
import app.lclock.core.stopwatchParts
import app.lclock.design.components.LiquidButton
import app.lclock.design.components.LiquidButtonVariant
import app.lclock.design.theme.LClockColors
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockSpacing
import app.lclock.design.theme.LClockTypography
import app.lclock.design.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.RoundedRectangle
import java.time.Duration

/**
 * Precision Stopwatch with clear CTA hierarchy (primary Start/Pause vs secondary Lap/Reset),
 * frame-aligned updates ONLY when visible & running, fastest/slowest lap highlights,
 * and honest reboot-pause indicator.
 */
@Composable
fun StopwatchScreen(
    stopwatch: Stopwatch,
    isVisible: Boolean,
    backdrop: Backdrop,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(stopwatch.running, isVisible, isResumed) {
        if (!stopwatch.running || !isVisible || !isResumed) return@LaunchedEffect
        while (true) {
            withFrameMillis {
                nowElapsed = SystemClock.elapsedRealtime()
            }
        }
    }

    val elapsed = stopwatch.elapsed(nowElapsed)
    val (p1, p2, p3) = elapsed.stopwatchParts()
    val hasProgress = stopwatch.running || elapsed > Duration.ZERO || stopwatch.laps.isNotEmpty()
    val fastest = stopwatch.fastest
    val slowest = stopwatch.slowest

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
    ) {
        Spacer(Modifier.height(16.dp))

        if (stopwatch.recoveredFromReboot) {
            Row(
                modifier = Modifier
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
            Spacer(Modifier.height(12.dp))
        }

        Text(
            text = "$p1:$p2.$p3",
            style = LClockTypography.HeroDisplay,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )

        Spacer(Modifier.height(24.dp))

        // Clear primary vs secondary CTA hierarchy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (stopwatch.running) {
                LiquidButton(
                    onClick = onLap,
                    backdrop = backdrop,
                    variant = LiquidButtonVariant.CLEAR_GLASS,
                    modifier = Modifier.weight(1f).height(54.dp),
                ) {
                    Icon(LClockIcons.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Lap", style = LClockTypography.BodyStrong)
                }
            } else if (hasProgress) {
                LiquidButton(
                    onClick = onReset,
                    backdrop = backdrop,
                    variant = LiquidButtonVariant.CLEAR_GLASS,
                    modifier = Modifier.weight(1f).height(54.dp),
                ) {
                    Icon(LClockIcons.Reset, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Reset", style = LClockTypography.BodyStrong)
                }
            }

            LiquidButton(
                onClick = onToggle,
                backdrop = backdrop,
                variant = LiquidButtonVariant.PRIMARY_TINTED,
                modifier = Modifier.weight(1.4f).height(54.dp),
            ) {
                Icon(
                    imageVector = if (stopwatch.running) LClockIcons.PauseFill else LClockIcons.PlayFill,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = when {
                        stopwatch.running -> "Pause"
                        hasProgress -> "Resume"
                        else -> "Start"
                    },
                    style = LClockTypography.BodyStrong,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(stopwatch.laps, key = { it.index }) { lap ->
                val shape = RoundedRectangle(LClockRadius.md)
                val tagColor = when (lap.index) {
                    fastest -> if (isDark) LClockColors.SuccessDark else LClockColors.SuccessLight
                    slowest -> if (isDark) LClockColors.DestructiveDark else LClockColors.DestructiveLight
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val (s1, s2, s3) = lap.split.stopwatchParts()
                val (t1, t2, t3) = lap.total.stopwatchParts()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), shape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Lap ${lap.index}",
                            style = LClockTypography.BodyStrong,
                            color = tagColor,
                        )
                        if (lap.index == fastest) {
                            Text("Fastest", style = MaterialTheme.typography.labelSmall, color = tagColor)
                        } else if (lap.index == slowest) {
                            Text("Slowest", style = MaterialTheme.typography.labelSmall, color = tagColor)
                        }
                    }
                    Text(
                        text = "+$s1:$s2.$s3",
                        style = LClockTypography.Caption,
                        color = tagColor,
                    )
                    Text(
                        text = "$t1:$t2.$t3",
                        style = LClockTypography.BodyStrong,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
