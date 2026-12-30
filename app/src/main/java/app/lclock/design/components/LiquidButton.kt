package app.lclock.design.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import app.lclock.design.glass.GlassStyle
import app.lclock.design.glass.GlassTier
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.glass.LocalSolidGlass
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionLevel
import app.lclock.design.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

enum class LiquidButtonVariant {
    PRIMARY_TINTED,
    CLEAR_GLASS,
    DESTRUCTIVE,
}

/**
 * Interactive Liquid Glass capsule button adapted from Kyant0/AndroidLiquidGlass catalog (Apache-2.0),
 * with explicit CTA hierarchy ([LiquidButtonVariant]), [GlassTier] fallback, and >= 48dp touch target.
 */
@Composable
fun LiquidButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    variant: LiquidButtonVariant = LiquidButtonVariant.CLEAR_GLASS,
    enabled: Boolean = true,
    isInteractive: Boolean = true,
    style: GlassStyle = LocalGlassStyle.current,
    tier: GlassTier = LocalGlassTier.current,
    motionLevel: MotionLevel = LocalMotionLevel.current,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveTier = clampGlassTier(tier, LocalGlassTier.current)
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope, motionLevel) {
        InteractiveHighlight(animationScope = animationScope, motionLevel = motionLevel)
    }

    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val tintColor = when (variant) {
        LiquidButtonVariant.PRIMARY_TINTED -> primary
        LiquidButtonVariant.DESTRUCTIVE -> error
        LiquidButtonVariant.CLEAR_GLASS -> Color.Unspecified
    }
    val contentColor = when (variant) {
        LiquidButtonVariant.PRIMARY_TINTED -> MaterialTheme.colorScheme.onPrimary
        LiquidButtonVariant.DESTRUCTIVE -> MaterialTheme.colorScheme.onError
        LiquidButtonVariant.CLEAR_GLASS -> MaterialTheme.colorScheme.onSurface
    }.let { if (enabled) it else it.copy(alpha = 0.45f) }

    val solidGlass = LocalSolidGlass.current
    val clearSurface = if (isDark) {
        Color(0xFF1E2025).copy(alpha = (style.surfaceOpacity + 0.14f).coerceIn(0.32f, 0.72f))
    } else {
        Color.White.copy(alpha = (style.surfaceOpacity + 0.34f).coerceIn(0.55f, 0.85f))
    }
    val rimColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.75f)
    val canStretch = isInteractive && enabled && motionLevel != MotionLevel.MINIMAL

    val backdropModifier = if (effectiveTier == GlassTier.MINIMAL) {
        val bg = when (variant) {
            LiquidButtonVariant.PRIMARY_TINTED -> primary
            LiquidButtonVariant.DESTRUCTIVE -> error
            LiquidButtonVariant.CLEAR_GLASS ->
                if (solidGlass) MaterialTheme.colorScheme.surface
                else clearSurface.copy(alpha = if (isDark) 0.90f else 0.94f)
        }
        Modifier
            .clip(Capsule())
            .background(if (enabled) bg else bg.copy(alpha = 0.45f))
            .border(1.dp, rimColor, Capsule())
    } else {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                blur(style.blurRadius.toPx().coerceAtLeast(4.dp.toPx()))
                if (effectiveTier == GlassTier.FULL && style.refractionHeight > 0.dp) {
                    lens(
                        refractionHeight = (style.refractionHeight * 0.75f).toPx().coerceAtLeast(8.dp.toPx()),
                        refractionAmount = (style.refractionAmount * 0.85f).toPx().coerceAtLeast(16.dp.toPx()),
                        chromaticAberration = style.chromaticAberration,
                    )
                }
            },
            highlight = {
                Highlight.Default.copy(alpha = style.highlightAlpha.coerceIn(0.20f, 0.85f))
            },
            shadow = {
                Shadow(
                    radius = 10.dp,
                    color = Color.Black.copy(alpha = if (isDark) 0.30f else 0.08f),
                )
            },
            layerBlock = if (canStretch) {
                {
                    val width = size.width.coerceAtLeast(1f)
                    val height = size.height.coerceAtLeast(1f)
                    val progress = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1f + 4.dp.toPx() / height, progress)
                    val maxOffset = size.minDimension
                    val offset = interactiveHighlight.offset
                    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset.coerceAtLeast(1f))
                    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset.coerceAtLeast(1f))
                    val maxDragScale = 4.dp.toPx() / height
                    val offsetAngle = atan2(offset.y, offset.x)
                    scaleX = scale + maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension.coerceAtLeast(1f)) * (width / height).fastCoerceAtMost(1f)
                    scaleY = scale + maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension.coerceAtLeast(1f)) * (height / width).fastCoerceAtMost(1f)
                }
            } else null,
            onDrawSurface = {
                if (tintColor != Color.Unspecified) {
                    drawRect(tintColor, blendMode = BlendMode.Hue)
                    drawRect(tintColor.copy(alpha = if (enabled) 0.82f else 0.40f))
                } else {
                    drawRect(clearSurface)
                }
            },
        )
    }

    Row(
        modifier = modifier
            .then(backdropModifier)
            .clickable(
                interactionSource = null,
                indication = if (canStretch) null else LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (canStretch) Modifier.then(interactiveHighlight.modifier).then(interactiveHighlight.gestureModifier)
                else Modifier,
            )
            .heightIn(min = 48.dp)
            .defaultMinSize(minWidth = 48.dp)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Circular Liquid Glass icon button (48dp+ touch target) for top chrome and detached `+` orb.
 */
@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    variant: LiquidButtonVariant = LiquidButtonVariant.CLEAR_GLASS,
    enabled: Boolean = true,
    style: GlassStyle = LocalGlassStyle.current,
    tier: GlassTier = LocalGlassTier.current,
    motionLevel: MotionLevel = LocalMotionLevel.current,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveTier = clampGlassTier(tier, LocalGlassTier.current)
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope, motionLevel) {
        InteractiveHighlight(animationScope = animationScope, motionLevel = motionLevel)
    }
    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val tintColor = when (variant) {
        LiquidButtonVariant.PRIMARY_TINTED -> primary
        LiquidButtonVariant.DESTRUCTIVE -> error
        LiquidButtonVariant.CLEAR_GLASS -> Color.Unspecified
    }
    val iconColor = when (variant) {
        LiquidButtonVariant.PRIMARY_TINTED -> MaterialTheme.colorScheme.onPrimary
        LiquidButtonVariant.DESTRUCTIVE -> MaterialTheme.colorScheme.onError
        LiquidButtonVariant.CLEAR_GLASS -> MaterialTheme.colorScheme.onSurface
    }.let { if (enabled) it else it.copy(alpha = 0.45f) }

    val solidGlass = LocalSolidGlass.current
    val clearSurface = if (isDark) {
        Color(0xFF1E2025).copy(alpha = (style.surfaceOpacity + 0.14f).coerceIn(0.32f, 0.72f))
    } else {
        Color.White.copy(alpha = (style.surfaceOpacity + 0.34f).coerceIn(0.55f, 0.85f))
    }
    val rimColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.75f)
    val canStretch = enabled && motionLevel != MotionLevel.MINIMAL

    val surfaceModifier = if (effectiveTier == GlassTier.MINIMAL) {
        val bg = when (variant) {
            LiquidButtonVariant.PRIMARY_TINTED -> primary
            LiquidButtonVariant.DESTRUCTIVE -> error
            LiquidButtonVariant.CLEAR_GLASS ->
                if (solidGlass) MaterialTheme.colorScheme.surface
                else clearSurface.copy(alpha = if (isDark) 0.90f else 0.94f)
        }
        Modifier
            .clip(Capsule())
            .background(bg)
            .border(1.dp, rimColor, Capsule())
    } else {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                blur(style.blurRadius.toPx().coerceAtLeast(6.dp.toPx()))
                if (effectiveTier == GlassTier.FULL && style.refractionHeight > 0.dp) {
                    lens(
                        refractionHeight = (style.refractionHeight * 0.8f).toPx().coerceAtLeast(10.dp.toPx()),
                        refractionAmount = (style.refractionAmount * 0.9f).toPx().coerceAtLeast(18.dp.toPx()),
                        chromaticAberration = style.chromaticAberration,
                    )
                }
            },
            highlight = {
                Highlight.Default.copy(alpha = style.highlightAlpha.coerceIn(0.25f, 0.85f))
            },
            shadow = {
                Shadow(
                    radius = 12.dp,
                    color = Color.Black.copy(alpha = if (isDark) 0.32f else 0.09f),
                )
            },
            layerBlock = if (canStretch) {
                {
                    val s = lerp(1f, 1.08f, interactiveHighlight.pressProgress)
                    scaleX = s
                    scaleY = s
                }
            } else null,
            onDrawSurface = {
                if (tintColor != Color.Unspecified) {
                    drawRect(tintColor, blendMode = BlendMode.Hue)
                    drawRect(tintColor.copy(alpha = if (enabled) 0.85f else 0.40f))
                } else {
                    drawRect(clearSurface)
                }
            },
        )
    }

    Box(
        modifier = modifier
            .size(size.coerceAtLeast(48.dp))
            .then(surfaceModifier)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = null,
                indication = if (canStretch) null else LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (canStretch) Modifier.then(interactiveHighlight.modifier).then(interactiveHighlight.gestureModifier)
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides iconColor) {
            content()
        }
    }
}
