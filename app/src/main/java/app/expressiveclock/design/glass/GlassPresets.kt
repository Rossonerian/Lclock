package app.expressiveclock.design.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Named glass characters. Each preset changes real effect magnitudes (blur, refraction, edge,
 * shadow, tint, surface opacity), not just a colour swap, so tier fallback has something to
 * degrade. Kept as `val`s for stable identity in `LocalGlassStyle`.
 */
object GlassPresets {

    /** High transparency, subtle distortion, bright edges, minimal tint. */
    val ClearGlass = GlassStyle(
        blurRadius = 8.dp,
        refractionHeight = 18.dp,
        refractionAmount = 12.dp,
        depthEffect = false,
        chromaticAberration = false,
        highlightWidth = 0.8.dp,
        highlightAlpha = 0.72f,
        innerShadowRadius = 8.dp,
        innerShadowAlpha = 0.06f,
        shadowRadius = 14.dp,
        shadowAlpha = 0.08f,
        tintColor = Color.White,
        tintOpacity = 0.03f,
        surfaceOpacity = 0.08f,
    )

    /** More diffusion, moderate blur, restrained highlights; the safe default for dense UI. */
    val SoftFrost = GlassStyle(
        blurRadius = 26.dp,
        refractionHeight = 10.dp,
        refractionAmount = 6.dp,
        depthEffect = false,
        chromaticAberration = false,
        highlightWidth = 0.5.dp,
        highlightAlpha = 0.34f,
        innerShadowRadius = 18.dp,
        innerShadowAlpha = 0.12f,
        shadowRadius = 22.dp,
        shadowAlpha = 0.12f,
        tintColor = Color(0xFFE8F1FF),
        tintOpacity = 0.10f,
        surfaceOpacity = 0.24f,
    )

    /** Dark body, deeper shadow, strong contrast for foreground sheets over bright content. */
    val SmokedGlass = GlassStyle(
        blurRadius = 18.dp,
        refractionHeight = 14.dp,
        refractionAmount = 10.dp,
        depthEffect = true,
        chromaticAberration = false,
        highlightWidth = 0.4.dp,
        highlightAlpha = 0.22f,
        innerShadowRadius = 24.dp,
        innerShadowAlpha = 0.24f,
        shadowRadius = 36.dp,
        shadowAlpha = 0.30f,
        tintColor = Color(0xFF0B1016),
        tintOpacity = 0.62f,
        surfaceOpacity = 0.52f,
    )

    /**
     * Stronger refraction and brighter edges. Chromatic dispersion is genuinely supported by
     * Backdrop: `effects/Lens.kt:20` declares `chromaticAberration: Boolean = false`, and
     * `Lens.kt:33-43` selects the "RefractionWithDispersion" runtime shader when it is true
     * (`Lens.kt:51-53` sets the uniform). It only runs on API 33+ with a CornerBasedShape —
     * `Lens.kt:22` returns early otherwise and `Lens.kt:116-119` throws for other shapes.
     */
    val Prismatic = GlassStyle(
        blurRadius = 12.dp,
        refractionHeight = 34.dp,
        refractionAmount = 28.dp,
        depthEffect = true,
        chromaticAberration = true,
        highlightWidth = 1.0.dp,
        highlightAlpha = 0.80f,
        innerShadowRadius = 10.dp,
        innerShadowAlpha = 0.08f,
        shadowRadius = 20.dp,
        shadowAlpha = 0.12f,
        tintColor = Color(0xFFEAF4FF),
        tintOpacity = 0.05f,
        surfaceOpacity = 0.10f,
    )

    val all: List<GlassStyle> = listOf(ClearGlass, SoftFrost, SmokedGlass, Prismatic)
}
