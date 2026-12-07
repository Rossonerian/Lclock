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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.expressiveclock.design.motion.LocalMotionLevel
import app.expressiveclock.design.motion.MotionTokens
import app.expressiveclock.design.motion.motionSpring
import com.kyant.backdrop.Backdrop

/** One dock cell: an icon plus its TalkBack label. */
data class GlassDockEntry(val icon: ImageVector, val label: String)

/** The four-slot prototype default; app navigation supplies its own [destinations]. */
private val DefaultDockEntries = listOf(
    GlassDockEntry(Icons.Outlined.Public, "Clock"),
    GlassDockEntry(Icons.Outlined.Alarm, "Alarms"),
    GlassDockEntry(Icons.Outlined.HourglassEmpty, "Timer"),
    GlassDockEntry(Icons.Outlined.Timer, "Stopwatch"),
)

private val DockItemHeight = 72.dp
private val IndicatorMax = 48.dp

/**
 * A floating dock made of ONE glass object: a single [GlassSurface] body sampled from the shared
 * backdrop, with ordinary (non-glass) items inside it. The selection pill is a tinted shape, not
 * another glass surface, so the dock never stacks independent frosted buttons.
 *
 * Callers supply their own [destinations] (icon + label per tab), a zero-based [selectedIndex],
 * and an [onSelect] that receives that index. When [pagePosition] is supplied the indicator reads
 * continuous pager progress during placement, so it tracks the user's finger without a trailing
 * spring; otherwise it springs to the selected slot. A non-empty [addLabel] opts the dock into a
 * stable trailing add slot inside the same glass body — [showAdd] only fades that slot, it never
 * changes the measured width, so navigation cannot make the dock jump.
 *
 * The indicator, the press compression and the add slot all resolve through [motionSpring], so
 * reduced-motion levels degrade automatically. Every cell is [DockItemHeight] tall (>= 48dp).
 */
@Composable
fun GlassDock(
    backdrop: Backdrop,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<GlassDockEntry> = DefaultDockEntries,
    pagePosition: (() -> Float)? = null,
    showAdd: Boolean = false,
    addLabel: String = "",
    onAdd: () -> Unit = {},
) {
    val entries = destinations
    // A label means an add action exists; reserve its slot unconditionally for a fixed stage.
    val hasAddSlot = addLabel.isNotEmpty()
    val motionLevel = LocalMotionLevel.current
    val haptics = LocalHapticFeedback.current
    var pressedIndex by remember { mutableIntStateOf(-1) }

    val compression by animateFloatAsState(
        targetValue = if (pressedIndex >= 0) 1f else 0f,
        animationSpec = motionSpring(MotionTokens.Snappy, motionLevel),
        label = "dockCompression",
    )
    val addAlpha by animateFloatAsState(
        targetValue = if (showAdd) 1f else 0f,
        animationSpec = motionSpring(MotionTokens.Snappy, motionLevel),
        label = "dockAddAlpha",
    )
    val addScale by animateFloatAsState(
        targetValue = if (showAdd) 1f else 0.78f,
        animationSpec = motionSpring(MotionTokens.Snappy, motionLevel),
        label = "dockAddScale",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 432.dp)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        val slotCount = entries.size + if (hasAddSlot) 1 else 0
        val cell: Dp = maxWidth / slotCount
        val indicatorSize = minOf(IndicatorMax, cell - 8.dp)
        val springOffset by animateDpAsState(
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
                        .offset {
                            // Read continuous pager progress during placement, not composition.
                            // No extra spring trails the user's finger.
                            val position = pagePosition?.invoke()?.coerceIn(0f, entries.lastIndex.toFloat())
                            val x = if (position == null) springOffset
                                else cell * position + (cell - indicatorSize) / 2
                            IntOffset(x.roundToPx(), ((DockItemHeight - indicatorSize) / 2).roundToPx())
                        }
                        .size(indicatorSize)
                        .clip(CircleShape)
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
                    if (hasAddSlot) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(DockItemHeight)
                                .graphicsLayer {
                                    alpha = addAlpha
                                    scaleX = addScale
                                    scaleY = addScale
                                }
                                .clearAndSetSemantics { if (showAdd) contentDescription = addLabel }
                                .clickable(
                                    enabled = showAdd,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onAdd,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
