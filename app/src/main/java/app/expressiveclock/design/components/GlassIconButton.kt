package app.expressiveclock.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.expressiveclock.design.motion.LocalMotionLevel
import com.kyant.backdrop.Backdrop

/**
 * Icon-only glass control. The shape is a 50% [RoundedCornerShape] rather than CircleShape:
 * Backdrop's lens rejects non-CornerBased shapes at runtime. Touch target is at least 48 dp.
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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
    val shape = RoundedCornerShape(percent = 50)

    GlassSurface(
        backdrop = backdrop,
        shape = shape,
        renderState = renderState,
        modifier = modifier
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = label },
        content = {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LocalContentColor.current.copy(alpha = if (enabled) 1f else 0.38f),
                )
            }
        },
    )
}
