package app.lclock.design.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.lclock.design.motion.LocalMotionLevel
import app.lclock.design.motion.MotionIntent
import app.lclock.design.motion.MotionLevel
import app.lclock.design.motion.MotionTokens
import app.lclock.design.motion.motionTween
import app.lclock.design.theme.LocalIsAmoledTheme
import app.lclock.design.theme.LocalIsDarkTheme

/**
 * Subtle Apple-inspired atmospheric depth field placed inside the captured `layerBackdrop`
 * sibling so Liquid Glass surfaces refract gentle tonal variation instead of a flat canvas.
 * Strictly pauses when lifecycle is not RESUMED or when MotionLevel is REDUCED/MINIMAL.
 */
@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val isDark = LocalIsDarkTheme.current
    val isAmoled = LocalIsAmoledTheme.current
    val motionLevel = LocalMotionLevel.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val shouldAnimate = animate &&
        lifecycleState.isAtLeast(Lifecycle.State.RESUMED) &&
        motionLevel == MotionLevel.STANDARD

    val drift = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "ambientDrift")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween<Float>(
                    durationMillis = MotionTokens.BackgroundDrift.durationMillis,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ambientPhase",
        )
        value
    } else {
        0.35f
    }

    val canvas = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvas),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val topAlpha = when {
                isAmoled -> 0.14f
                isDark -> 0.18f
                else -> 0.11f
            }
            val bottomAlpha = when {
                isAmoled -> 0.10f
                isDark -> 0.14f
                else -> 0.08f
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = topAlpha), Color.Transparent),
                    center = Offset(w * (0.22f + 0.12f * drift), h * (0.16f + 0.06f * drift)),
                    radius = w * 0.85f,
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.22f + 0.12f * drift), h * (0.16f + 0.06f * drift)),
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = bottomAlpha), Color.Transparent),
                    center = Offset(w * (0.80f - 0.12f * drift), h * (0.84f - 0.06f * drift)),
                    radius = w * 0.90f,
                ),
                radius = w * 0.90f,
                center = Offset(w * (0.80f - 0.12f * drift), h * (0.84f - 0.06f * drift)),
            )
        }
    }
}
