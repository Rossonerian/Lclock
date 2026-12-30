package app.lclock.design.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/**
 * Still atmospheric background: solid canvas plus one still circle (620 dp diameter,
 * centered horizontally, top at -290 dp) tinted with primary at 10% over background.
 */
@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val canvas = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvas),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val radius = 310.dp.toPx()
            val top = (-290).dp.toPx()
            drawCircle(
                color = primary.copy(alpha = 0.10f),
                radius = radius,
                center = Offset(size.width / 2f, top + radius),
            )
        }
    }
}
