package app.expressiveclock.design.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Immutable description of one glass surface.
 *
 * Every effect value is centralised here: the eventual Backdrop-backed modifier will only
 * translate these fields into `blur`/`lens`/`colorFilter`/`highlight`/`innerShadow`/`shadow`
 * calls. No effect magnitude is hard-coded at a call site (see DECISIONS.md D15).
 *
 * Mapping to the verified library API (research/reference-repos/android-liquid-glass):
 * - [blurRadius] -> `effects/blur/Blur.kt:9` `BackdropEffectScope.blur(radius)`
 * - [refractionHeight], [refractionAmount], [depthEffect], [chromaticAberration]
 *   -> `effects/Lens.kt:16` `BackdropEffectScope.lens(...)`
 * - [tintColorFilter] -> `effects/ColorFilter.kt:11` `BackdropEffectScope.colorFilter(...)`
 * - [highlightWidth], [highlightAlpha] -> `highlight/Highlight.kt:10` `Highlight(width, alpha=...)`
 * - [innerShadowRadius], [innerShadowAlpha] -> `shadow/InnerShadow.kt:17`
 * - [shadowRadius], [shadowAlpha] -> `shadow/Shadow.kt:14`
 * - [surfaceOpacity] -> `onDrawSurface` of `DrawBackdropModifier.kt:80` `drawBackdrop(...)`
 *
 * Lens/dispersion requires API 33+ and a CornerBased-shaped surface; the tier resolver drops
 * these values on weaker devices.
 */
@Immutable
data class GlassStyle(
    val blurRadius: Dp = 10.dp,
    val refractionHeight: Dp = 20.dp,
    val refractionAmount: Dp = 14.dp,
    val depthEffect: Boolean = false,
    val chromaticAberration: Boolean = false,
    val highlightWidth: Dp = 0.6.dp,
    val highlightAlpha: Float = 0.55f,
    val innerShadowRadius: Dp = 12.dp,
    val innerShadowAlpha: Float = 0.10f,
    val shadowRadius: Dp = 18.dp,
    val shadowAlpha: Float = 0.10f,
    val tintColor: Color = Color.White,
    val tintOpacity: Float = 0.04f,
    val surfaceOpacity: Float = 0.10f,
) {
    init {
        require(blurRadius.value >= 0f) { "blurRadius must not be negative" }
        require(refractionHeight.value >= 0f) { "refractionHeight must not be negative" }
        require(refractionAmount.value >= 0f) { "refractionAmount must not be negative" }
        require(highlightWidth.value >= 0f) { "highlightWidth must not be negative" }
        require(innerShadowRadius.value >= 0f) { "innerShadowRadius must not be negative" }
        require(shadowRadius.value >= 0f) { "shadowRadius must not be negative" }
        require(highlightAlpha in 0f..1f) { "highlightAlpha must be in 0..1" }
        require(innerShadowAlpha in 0f..1f) { "innerShadowAlpha must be in 0..1" }
        require(shadowAlpha in 0f..1f) { "shadowAlpha must be in 0..1" }
        require(tintOpacity in 0f..1f) { "tintOpacity must be in 0..1" }
        require(surfaceOpacity in 0f..1f) { "surfaceOpacity must be in 0..1" }
    }

    /**
     * 4x5 matrix that lerps the backdrop toward [tintColor] by [tintOpacity], leaving alpha
     * untouched so the underlying luminance stays readable. Consumed by Backdrop's
     * `colorFilter` effect; returned separately so tests can inspect the numbers.
     */
    fun tintColorMatrix(): ColorMatrix {
        val amount = tintOpacity.coerceIn(0f, 1f)
        val keep = 1f - amount
        return ColorMatrix(
            floatArrayOf(
                keep, 0f, 0f, 0f, tintColor.red * amount,
                0f, keep, 0f, 0f, tintColor.green * amount,
                0f, 0f, keep, 0f, tintColor.blue * amount,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    fun tintColorFilter(): ColorFilter = ColorMatrixColorFilter(tintColorMatrix())
}

/** The style inherited by glass surfaces. Override with [ProvideGlassStyle]. */
val LocalGlassStyle = compositionLocalOf { GlassStyle() }

@Composable
fun ProvideGlassStyle(style: GlassStyle, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalGlassStyle provides style, content)
}
