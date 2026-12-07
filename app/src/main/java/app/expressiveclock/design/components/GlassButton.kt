package app.expressiveclock.design.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.vector.ImageVector
import app.expressiveclock.design.motion.LocalMotionLevel
import com.kyant.backdrop.Backdrop

/**
 * A real glass button. Press/focus/disable change the Backdrop effect parameters through
 * [GlassRenderState] — the refraction shrinks on press, the highlight and surface tint strengthen,
 * and a disabled button keeps a static, quiet state. Every transition uses the Snappy motion
 * token through [animateGlassRenderState]; no local animation specs are written here.
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    label: String,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val motionLevel = LocalMotionLevel.current
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(pressed, enabled) {
        if (pressed && enabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val target = when {
        !enabled -> GlassRenderStates.Disabled
        pressed -> GlassRenderStates.Pressed
        focused -> GlassRenderStates.Focused
        else -> GlassRenderStates.Rest
    }
    val renderState = animateGlassRenderState(target, motionLevel)

    GlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(24.dp),
        renderState = renderState,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            // One TalkBack node only: clear the Text/Icon descendants and put the label on this
            // node. clearAndSetSemantics goes BEFORE clickable so its Button role/onClick survive.
            .clearAndSetSemantics { contentDescription = label }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = LocalContentColor.current.copy(alpha = if (enabled) 1f else 0.38f),
            )
        }
    }
}
