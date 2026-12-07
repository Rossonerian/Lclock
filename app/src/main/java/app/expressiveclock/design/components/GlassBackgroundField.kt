package app.expressiveclock.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.expressiveclock.design.motion.LocalMotionLevel
import app.expressiveclock.design.motion.MotionLevel
import app.expressiveclock.design.motion.MotionIntent
import app.expressiveclock.design.motion.MotionTokens
import app.expressiveclock.design.motion.animateBackgroundDrift
import app.expressiveclock.design.motion.motionTween

/**
 * A quiet, slowly drifting gradient field that gives Backdrop something real to sample.
 *
 * The drift is decorative atmosphere, not state feedback: it animates ONLY at
 * [MotionLevel.STANDARD], on a several-second [MotionTokens.BackgroundDrift] cycle. At REDUCED
 * and MINIMAL the field is static (no coroutine loop at all) — halving a 420 ms loop would make
 * it faster, not calmer, and MINIMAL must not spin a snap-spec loop. The decision is the pure
 * [animateBackgroundDrift] seam, so MotionSpecs' REDUCED mapping stays correct for feedback.
 *
 * It is also lifecycle-aware: the animation coroutine only exists while the owner is at least
 * RESUMED (and [animate] is true), so no infinite animation keeps running off-screen or paused.
 */
@Composable
fun GlassBackgroundField(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val motionLevel = LocalMotionLevel.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val visible = animate && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    val phase = remember { Animatable(0f) }
    LaunchedEffect(visible, motionLevel) {
        if (!visible || !animateBackgroundDrift(motionLevel)) {
            // Static field at REDUCED/MINIMAL (and while paused/off-screen): park the phase so a
            // later STANDARD resume starts from the calm, original gradient rather than a stuck value.
            phase.snapTo(0f)
            return@LaunchedEffect
        }
        val spec = motionTween<Float>(MotionTokens.BackgroundDrift, motionLevel, MotionIntent.DECORATIVE)
        // A continuous oscillation (0 -> 1 -> 0) avoids the jump of a wrapping repeat.
        while (true) {
            phase.animateTo(1f, animationSpec = spec)
            phase.animateTo(0f, animationSpec = spec)
        }
    }

    val surface = MaterialTheme.colorScheme.surface
    val warm = lerp(surface, MaterialTheme.colorScheme.primary, 0.42f)
    val cool = lerp(surface, MaterialTheme.colorScheme.tertiary, 0.34f)

    Box(
        modifier.drawBehind {
            val p = phase.value
            drawRect(surface)
            drawRect(
                Brush.radialGradient(
                    colors = listOf(warm.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * (0.25f + 0.45f * p), size.height * (0.22f + 0.25f * p)),
                    radius = size.minDimension * (0.9f + 0.2f * p),
                ),
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(cool.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(size.width * (0.82f - 0.4f * p), size.height * (0.78f - 0.3f * p)),
                    radius = size.minDimension * (0.8f + 0.25f * (1f - p)),
                ),
            )
        },
    )
}
