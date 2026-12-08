package app.lclock.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lclock.design.glass.GlassStyle
import app.lclock.design.glass.GlassTier
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangle

/**
 * G2 continuous squircle Liquid Glass container (`com.kyant.shapes.RoundedRectangle`).
 * Used for floating banners, previews, and sheets — never placed behind primary clock digits.
 */
@Composable
fun LiquidCard(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LClockRadius.lg,
    style: GlassStyle = LocalGlassStyle.current,
    tier: GlassTier = LocalGlassTier.current,
    tintOverride: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val effectiveTier = clampGlassTier(tier, LocalGlassTier.current)
    val shape = RoundedRectangle(cornerRadius)
    val surfaceColor = when {
        tintOverride != Color.Unspecified -> tintOverride
        isDark -> Color(0xFF1A1B20).copy(alpha = (style.surfaceOpacity + 0.16f).coerceIn(0.36f, 0.78f))
        else -> Color.White.copy(alpha = (style.surfaceOpacity + 0.36f).coerceIn(0.62f, 0.88f))
    }
    val rimColor = if (isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.80f)

    val containerModifier = if (effectiveTier == GlassTier.MINIMAL) {
        modifier
            .clip(shape)
            .background(surfaceColor.copy(alpha = if (isDark) 0.90f else 0.95f))
            .border(1.dp, rimColor, shape)
    } else {
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(style.blurRadius.toPx().coerceAtLeast(6.dp.toPx()))
                if (effectiveTier == GlassTier.FULL && style.refractionHeight > 0.dp) {
                    lens(
                        refractionHeight = (style.refractionHeight * 0.65f).toPx().coerceAtLeast(8.dp.toPx()),
                        refractionAmount = (style.refractionAmount * 0.75f).toPx().coerceAtLeast(14.dp.toPx()),
                        chromaticAberration = style.chromaticAberration,
                    )
                }
            },
            highlight = {
                Highlight.Default.copy(alpha = style.highlightAlpha.coerceIn(0.20f, 0.75f))
            },
            shadow = {
                Shadow(
                    radius = 12.dp,
                    color = Color.Black.copy(alpha = if (isDark) 0.28f else 0.06f),
                )
            },
            onDrawSurface = { drawRect(surfaceColor) },
        )
    }

    Box(modifier = containerModifier) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}
