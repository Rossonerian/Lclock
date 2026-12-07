package app.expressiveclock.design.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.expressiveclock.design.motion.LocalMotionLevel
import app.expressiveclock.design.motion.MotionTokens
import app.expressiveclock.design.motion.motionSpring
import com.kyant.backdrop.Backdrop

private data class DockEntry(val icon: ImageVector, val label: String)

private val DockItemHeight = 72.dp
private val IndicatorMax = 48.dp

/**
 * A floating dock made of ONE glass object: a single [GlassSurface] body sampled from the shared
 * backdrop, with four ordinary (non-glass) items inside it. The selection pill is a tinted shape,
 * not another glass surface, so the dock never stacks four independent frosted buttons.
 *
 * The indicator travels on the Snappy spring; the whole body compresses slightly on press. Both
 * animations resolve through [motionSpring], so reduced-motion levels degrade automatically.
 */
@Composable
fun GlassDock(
    backdrop: Backdrop,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = listOf(
        DockEntry(Icons.Outlined.Public, "Clock"),
        DockEntry(Icons.Outlined.Alarm, "Alarms"),
        DockEntry(Icons.Outlined.HourglassEmpty, "Timer"),
        DockEntry(Icons.Outlined.Timer, "Stopwatch"),
    )
    val motionLevel = LocalMotionLevel.current
    val haptics = LocalHapticFeedback.current
    var pressedIndex by remember { mutableIntStateOf(-1) }

    val compression by animateFloatAsState(
        targetValue = if (pressedIndex >= 0) 1f else 0f,
        animationSpec = motionSpring(MotionTokens.Snappy, motionLevel),
        label = "dockCompression",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 432.dp)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        val cell: Dp = maxWidth / entries.size
        val indicatorSize = minOf(IndicatorMax, cell - 8.dp)
        val indicatorOffset by animateDpAsState(
            targetValue = cell * (selectedIndex.coerceIn(0, entries.lastIndex) + 0.5f) - indicatorSize / 2,
            animationSpec = motionSpring(MotionTokens.Snappy, motionLevel),
            label = "dockIndicator",
        )

        GlassSurface(
            backdrop = backdrop,
            shape = RoundedCornerShape(36.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(DockItemHeight)
                .graphicsLayer {
                    val scale = 1f - 0.04f * compression
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset, y = (DockItemHeight - indicatorSize) / 2)
                        .size(indicatorSize)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    entries.forEachIndexed { index, entry ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val isSelected = index == selectedIndex
                        LaunchedEffect(pressed) {
                            if (pressed) {
                                pressedIndex = index
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (pressedIndex == index) {
                                pressedIndex = -1
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(DockItemHeight)
                                // One TalkBack node per item: the icon and Text children are
                                // merged into the label, plus the selected state for the tab.
                                // clearAndSetSemantics precedes clickable so Role.Tab survives.
                                .clearAndSetSemantics {
                                    contentDescription = entry.label
                                    selected = isSelected
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(index) },
                                ),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val tint = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                            Icon(entry.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = entry.label,
                                color = tint,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}
