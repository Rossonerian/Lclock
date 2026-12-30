package app.lclock.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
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
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * Symmetrical Liquid Glass tab bar adapted from Kyant0/AndroidLiquidGlass catalog (Apache-2.0).
 * Uses `com.kyant.shapes.Capsule`, enforces [GlassTier] fallbacks (`FULL`/`REDUCED`/`MINIMAL`),
 * honors [LocalGlassStyle] & [LocalMotionLevel], and refracts scrolling content underneath.
 */
@Composable
fun LiquidBottomTabs(
    selectedTabIndex: () -> Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    style: GlassStyle = LocalGlassStyle.current,
    tier: GlassTier = LocalGlassTier.current,
    motionLevel: MotionLevel = LocalMotionLevel.current,
    hapticsEnabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val accentColor = MaterialTheme.colorScheme.primary
    val containerColor = if (isDark) {
        Color(0xFF141518).copy(alpha = (style.surfaceOpacity + 0.14f).coerceIn(0.32f, 0.72f))
    } else {
        Color(0xFFFAFAFC).copy(alpha = (style.surfaceOpacity + 0.22f).coerceIn(0.45f, 0.80f))
    }
    val rimColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    val solidGlass = LocalSolidGlass.current
    val effectiveTier = clampGlassTier(tier, LocalGlassTier.current)
    val tabsBackdrop = rememberLayerBackdrop()
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            (constraints.maxWidth.toFloat() - 8.dp.toPx()).coerceAtLeast(1f) / tabsCount.coerceAtLeast(1)
        }

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, motionLevel) {
            derivedStateOf {
                if (motionLevel == MotionLevel.MINIMAL) return@derivedStateOf 0f
                val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val fraction = (offsetAnimation.value / maxW).fastCoerceIn(-1f, 1f)
                with(density) { 4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
            }
        }

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        // The caller passes a new lambda on every tab change. The long-lived effects and drag
        // callbacks below must read the newest one, or the highlight stays on the first tab.
        val latestSelectedTabIndex by rememberUpdatedState(selectedTabIndex)
        val latestOnTabSelected by rememberUpdatedState(onTabSelected)
        var currentIndex by remember { mutableIntStateOf(selectedTabIndex()) }
        val dampedDragAnimation = remember(animationScope, motionLevel, tabsCount) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedTabIndex().toFloat(),
                valueRange = 0f..(tabsCount - 1).coerceAtLeast(1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = if (motionLevel == MotionLevel.MINIMAL) 1f else 74f / 56f,
                motionLevel = motionLevel,
                onDragStarted = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onDragStopped = {
                    val targetIndex = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                    if (targetIndex != currentIndex && hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat()),
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                },
            )
        }

        LaunchedEffect(Unit) {
            snapshotFlow { latestSelectedTabIndex() }
                .collectLatest { index -> currentIndex = index }
        }
        LaunchedEffect(dampedDragAnimation) {
            snapshotFlow { currentIndex }
                .drop(1)
                .collectLatest { index ->
                    dampedDragAnimation.animateToValue(index.toFloat())
                    if (index != latestSelectedTabIndex()) latestOnTabSelected(index)
                }
        }

        val interactiveHighlight = remember(animationScope, motionLevel) {
            InteractiveHighlight(
                animationScope = animationScope,
                motionLevel = motionLevel,
                position = { size, _ ->
                    Offset(
                        if (isLtr) (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset
                        else size.width - (dampedDragAnimation.value + 0.5f) * tabWidth + panelOffset,
                        size.height / 2f,
                    )
                },
            )
        }

        val baseRowModifier = Modifier
            .graphicsLayer { translationX = panelOffset }
            .then(
                if (effectiveTier == GlassTier.MINIMAL) {
                    val minimalBg = if (solidGlass) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        containerColor.copy(alpha = if (isDark) 0.88f else 0.92f)
                    }
                    Modifier
                        .clip(Capsule())
                        .background(minimalBg)
                        .border(1.dp, rimColor, Capsule())
                } else {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(style.blurRadius.toPx().coerceAtLeast(8.dp.toPx()))
                            if (effectiveTier == GlassTier.FULL && style.refractionHeight > 0.dp) {
                                lens(
                                    refractionHeight = style.refractionHeight.toPx().coerceAtLeast(16.dp.toPx()),
                                    refractionAmount = style.refractionAmount.toPx().coerceAtLeast(22.dp.toPx()),
                                    chromaticAberration = style.chromaticAberration,
                                )
                            }
                        },
                        highlight = {
                            Highlight.Default.copy(alpha = style.highlightAlpha.coerceIn(0.25f, 0.85f))
                        },
                        shadow = {
                            Shadow(
                                radius = 14.dp,
                                color = Color.Black.copy(alpha = if (isDark) 0.36f else 0.10f),
                            )
                        },
                        layerBlock = {
                            if (motionLevel != MotionLevel.MINIMAL) {
                                val progress = dampedDragAnimation.pressProgress
                                val scale = lerp(1f, 1f + 12.dp.toPx() / size.width.coerceAtLeast(1f), progress)
                                scaleX = scale
                                scaleY = scale
                            }
                        },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                },
            )
            .then(interactiveHighlight.modifier)
            .height(64.dp)
            .fillMaxWidth()
            .padding(4.dp)

        Row(
            modifier = baseRowModifier,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )

        if (effectiveTier != GlassTier.MINIMAL) {
            CompositionLocalProvider(
                LocalLiquidBottomTabScale provides {
                    if (motionLevel == MotionLevel.MINIMAL) 1f
                    else lerp(1f, 1.16f, dampedDragAnimation.pressProgress)
                },
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer { translationX = panelOffset }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                vibrancy()
                                blur(8.dp.toPx())
                                if (effectiveTier == GlassTier.FULL) {
                                    lens(20.dp.toPx() * progress, 22.dp.toPx() * progress)
                                }
                            },
                            highlight = {
                                Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress)
                            },
                            onDrawSurface = { drawRect(containerColor) },
                        )
                        .then(interactiveHighlight.modifier)
                        .height(56.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }

        val pillModifier = Modifier
            .padding(horizontal = 4.dp)
            .graphicsLayer {
                translationX =
                    if (isLtr) dampedDragAnimation.value * tabWidth + panelOffset
                    else size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
            }
            .then(interactiveHighlight.gestureModifier)
            .then(dampedDragAnimation.modifier)
            .then(
                if (effectiveTier == GlassTier.MINIMAL) {
                    val pillBg = if (solidGlass) {
                        lerp(MaterialTheme.colorScheme.surface, accentColor, if (isDark) 0.24f else 0.14f)
                    } else {
                        accentColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                    }
                    Modifier
                        .clip(Capsule())
                        .background(pillBg)
                } else {
                    Modifier.drawBackdrop(
                        backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                        shape = { Capsule() },
                        effects = {
                            if (effectiveTier == GlassTier.FULL) {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    10.dp.toPx() * progress,
                                    14.dp.toPx() * progress,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = {
                            Highlight.Default.copy(alpha = dampedDragAnimation.pressProgress)
                        },
                        shadow = {
                            Shadow(alpha = dampedDragAnimation.pressProgress)
                        },
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            InnerShadow(radius = 8.dp * progress, alpha = progress)
                        },
                        layerBlock = {
                            if (motionLevel != MotionLevel.MINIMAL) {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                                val velocity = dampedDragAnimation.velocity / 10f
                                scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                                scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                            }
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(
                                if (isDark) Color.White.copy(alpha = 0.12f)
                                else Color.Black.copy(alpha = 0.08f),
                                alpha = 1f - progress,
                            )
                            drawRect(Color.Black.copy(alpha = 0.03f * progress))
                        },
                    )
                },
            )
            .height(56.dp)
            .fillMaxWidth(1f / tabsCount.coerceAtLeast(1))

        Box(pillModifier)
    }
}
