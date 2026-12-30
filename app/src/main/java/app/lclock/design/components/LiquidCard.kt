package app.lclock.design.components

import androidx.compose.foundation.background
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
import app.lclock.design.glass.GlassStyle
import app.lclock.design.glass.GlassTier
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.theme.LClockRadius
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.RoundedRectangle

/**
 * G2 continuous squircle solid surface card (`com.kyant.shapes.RoundedRectangle`).
 * Signature is preserved for caller compatibility; backdrop, style, and tier are unused.
 */
@Composable
fun LiquidCard(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LClockRadius.xl,
    style: GlassStyle = LocalGlassStyle.current,
    tier: GlassTier = LocalGlassTier.current,
    tintOverride: Color = Color.Unspecified,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedRectangle(cornerRadius)
    val surfaceColor = if (tintOverride != Color.Unspecified) {
        tintOverride
    } else {
        MaterialTheme.colorScheme.surface
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(surfaceColor),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}
