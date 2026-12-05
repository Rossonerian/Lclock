package app.expressiveclock.design.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.expressiveclock.BuildConfig

/**
 * Small diagnostic badge for the glass prototype. Compiles to a no-op in release builds;
 * the caller supplies the tier and preset name so no capability probing happens in the overlay.
 */
@Composable
fun GlassDebugOverlay(
    tier: GlassTier,
    presetName: String,
    modifier: Modifier = Modifier,
) {
    if (!BuildConfig.DEBUG) return
    Text(
        text = "Glass · $tier · $presetName",
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
    )
}
