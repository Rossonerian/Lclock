package app.lclock.alarm

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

private const val MIN_TEXT_CONTRAST = 4.5f
private const val BLEND_STEPS = 20

internal fun textContrast(a: Color, b: Color): Float {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * The color of the circle behind the time. The system can hand out a much lighter container color
 * than usual, for example before the first unlock after a restart. The time and date are light and
 * run past the circle onto [background], so the circle is darkened until [text] is readable on it.
 */
internal fun ringingCircleColor(container: Color, background: Color, text: Color): Color {
    for (step in 0..BLEND_STEPS) {
        val candidate = lerp(container, background, step / BLEND_STEPS.toFloat())
        if (textContrast(candidate, text) >= MIN_TEXT_CONTRAST) return candidate
    }
    return background
}
