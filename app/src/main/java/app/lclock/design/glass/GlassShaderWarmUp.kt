package app.lclock.design.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.shapes.Capsule

/**
 * Pre-compiles AGSL Backdrop shaders once on the first idle frame on [GlassTier.FULL] devices,
 * eliminating first-interaction shader compilation jank when opening a sheet or scrubbing the dock.
 * Clean MIT implementation; renders 1dp offscreen-alpha box and removes itself immediately after.
 */
@Composable
fun GlassShaderWarmUp(
    backdrop: Backdrop,
    tier: GlassTier = LocalGlassTier.current,
) {
    if (tier != GlassTier.FULL) return
    var warmed by remember { mutableStateOf(false) }
    if (warmed) return

    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        warmed = true
    }

    Box(
        modifier = Modifier
            .size(1.dp)
            .alpha(0f)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(4f.dp.toPx())
                    lens(4f.dp.toPx(), 8f.dp.toPx(), chromaticAberration = true)
                },
            ),
    )
}
