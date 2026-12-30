package app.lclock.design.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.lclock.design.glass.GlassStyle
import app.lclock.design.glass.GlassTier
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalSolidGlass
import app.lclock.design.glass.rememberGlassTier
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionLevel
import app.lclock.design.motion.MotionTokens
import app.lclock.design.motion.motionSpring
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorFilter
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/*
 * The drawBackdrop composition pattern is adapted from the liquid-glass sample catalog in
 * research/reference-repos/android-liquid-glass (Apache License 2.0, Copyright 2025 Kyant).
 * All effect magnitudes here come from LocalGlassStyle / GlassPresets; this file only maps
 * those values (plus interaction multipliers) to the verified Backdrop effect API.
 */

/**
 * Optional tier override for a subtree. `null` means "probe the device"; the prototype uses this
 * to demonstrate every tier on one device without touching the pure resolver in design/glass.
 * The value is NOT trusted directly: [GlassSurface] clamps it against device capability so an
 * override can only ever downgrade.
 */
val LocalGlassTier = compositionLocalOf<GlassTier?> { null }

/**
 * Cap for the MINIMAL-tier tint blend. The MINIMAL branch has no render effects and cannot
 * re-derive the text colour, so it stays close enough to the theme surface for AA contrast even
 * for a heavy preset such as Smoked (tintOpacity 0.62).
 */
private const val MINIMAL_MAX_TINT_BLEND = 0.35f

/**
 * Interaction multipliers applied to the style's real effect values. These are response
 * coefficients, not effect magnitudes: the radii, alphas and widths still live in GlassStyle.
 */
data class GlassRenderState(
    val refractionScale: Float = 1f,
    val highlightAlphaScale: Float = 1f,
    val surfaceOpacityScale: Float = 1f,
    val shadowScale: Float = 1f,
)

object GlassRenderStates {
    val Rest = GlassRenderState()
    val Pressed = GlassRenderState(
        refractionScale = 0.86f,
        highlightAlphaScale = 1.35f,
        surfaceOpacityScale = 1.6f,
        shadowScale = 0.8f,
    )
    val Focused = GlassRenderState(
        refractionScale = 1.06f,
        highlightAlphaScale = 1.2f,
        surfaceOpacityScale = 1.2f,
        shadowScale = 1f,
    )
    /** Disabled surfaces stay visually quiet: no lens growth, no highlight churn. */
    val Disabled = GlassRenderState(
        refractionScale = 1f,
        highlightAlphaScale = 0.35f,
        surfaceOpacityScale = 0.6f,
        shadowScale = 0.5f,
    )
}

/** Animates each multiplier with the shared Snappy spring (or its reduced-motion mapping). */
@Composable
fun animateGlassRenderState(
    target: GlassRenderState,
    motionLevel: MotionLevel = LocalMotionLevel.current,
): GlassRenderState {
    val spec: AnimationSpec<Float> = motionSpring(MotionTokens.Snappy, motionLevel)
    val refraction by animateFloatAsState(target.refractionScale, spec, label = "glassRefraction")
    val highlight by animateFloatAsState(target.highlightAlphaScale, spec, label = "glassHighlight")
    val opacity by animateFloatAsState(target.surfaceOpacityScale, spec, label = "glassOpacity")
    val shadow by animateFloatAsState(target.shadowScale, spec, label = "glassShadow")
    return GlassRenderState(refraction, highlight, opacity, shadow)
}

/**
 * One glass surface: a real Backdrop sample of the screen behind it, not a translucent Material
 * card. A [CornerBasedShape] is required because Backdrop's lens throws for any other shape.
 *
 * [backdrop] is the single source shared by every glass element on screen; many surfaces may
 * sample the same LayerBackdrop. Effect values come only from [style] (LocalGlassStyle by default).
 */
@Composable
fun GlassSurface(
    backdrop: Backdrop,
    shape: CornerBasedShape = RoundedCornerShape(16.dp),
    modifier: Modifier = Modifier,
    style: GlassStyle = LocalGlassStyle.current,
    renderState: GlassRenderState = GlassRenderStates.Rest,
    tier: GlassTier? = null,
    content: @Composable () -> Unit,
) {
    val deviceTier = rememberGlassTier()
    // An explicit tier, then the subtree override, are requests only: clamp against the real
    // device tier so no consumer can ask for effects the hardware cannot render.
    val effectiveTier = clampGlassTier(tier ?: LocalGlassTier.current, deviceTier)

    if (effectiveTier == GlassTier.MINIMAL) {
        // No render effects exist at this tier. Composite a restrained tint over the theme
        // surface so text keeps its designed contrast; the blend is capped because there is no
        // place here to re-derive the text colour for a heavy tint.
        val baseColor = lerp(
            MaterialTheme.colorScheme.surface,
            style.tintColor,
            style.tintOpacity.coerceAtMost(MINIMAL_MAX_TINT_BLEND),
        )
        val minimalColor = if (LocalSolidGlass.current) baseColor.copy(alpha = 1f) else baseColor
        Box(modifier.background(minimalColor, shape)) { content() }
        return
    }

    Box(
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (style.blurRadius.value > 0f) {
                    blur(radius = style.blurRadius.toPx())
                }
                // Lens (and dispersion) is FULL-only: REDUCED devices and user overrides must
                // never ask Backdrop for a runtime shader. Shape is CornerBased, so it is safe.
                if (effectiveTier == GlassTier.FULL &&
                    style.refractionHeight.value > 0f && style.refractionAmount.value > 0f
                ) {
                    lens(
                        refractionHeight = style.refractionHeight.toPx() * renderState.refractionScale,
                        refractionAmount = style.refractionAmount.toPx() * renderState.refractionScale,
                        depthEffect = style.depthEffect,
                        chromaticAberration = style.chromaticAberration,
                    )
                }
                // Backdrop has no tint effect; its colourFilter effect carries the style matrix.
                colorFilter(style.tintColorFilter())
            },
            highlight = {
                Highlight(
                    width = style.highlightWidth,
                    alpha = (style.highlightAlpha * renderState.highlightAlphaScale).coerceIn(0f, 1f),
                )
            },
            shadow = {
                Shadow(
                    radius = style.shadowRadius,
                    alpha = (style.shadowAlpha * renderState.shadowScale).coerceIn(0f, 1f),
                )
            },
            innerShadow = if (effectiveTier == GlassTier.FULL) ({
                InnerShadow(
                    radius = style.innerShadowRadius,
                    alpha = (style.innerShadowAlpha * renderState.shadowScale).coerceIn(0f, 1f),
                )
            }) else null,
            onDrawSurface = {
                drawRect(
                    color = style.tintColor.copy(
                        alpha = (style.surfaceOpacity * renderState.surfaceOpacityScale).coerceIn(0f, 1f),
                    ),
                )
            },
        ),
    ) { content() }
}
