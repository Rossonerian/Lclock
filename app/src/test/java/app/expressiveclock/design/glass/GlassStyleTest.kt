package app.expressiveclock.design.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassStyleTest {

    @Test
    fun defaultStyleAndPresetsSatisfyInvariants() {
        val styles = listOf(GlassStyle()) + GlassPresets.all
        styles.forEach { style ->
            assertTrueNonNegative(style.blurRadius.value)
            assertTrueNonNegative(style.refractionHeight.value)
            assertTrueNonNegative(style.refractionAmount.value)
            assertTrueNonNegative(style.highlightWidth.value)
            assertTrueNonNegative(style.innerShadowRadius.value)
            assertTrueNonNegative(style.shadowRadius.value)
            listOf(
                style.highlightAlpha, style.innerShadowAlpha, style.shadowAlpha,
                style.tintOpacity, style.surfaceOpacity,
            ).forEach { alpha -> assertTrue(alpha in 0f..1f) }
        }
    }

    @Test
    fun invalidEffectMagnitudesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { GlassStyle(blurRadius = -1f.dp) }
        assertThrows(IllegalArgumentException::class.java) {
            GlassStyle(refractionAmount = -1f.dp)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GlassStyle(highlightAlpha = 1.1f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GlassStyle(tintOpacity = -0.1f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GlassStyle(surfaceOpacity = 2f)
        }
    }

    @Test
    fun styleIsImmutableValueObject() {
        val base = GlassPresets.ClearGlass
        val changed = base.copy(blurRadius = 42f.dp)
        assertEquals(8f, base.blurRadius.value, 0f)
        assertEquals(42f, changed.blurRadius.value, 0f)
        assertEquals(base, GlassPresets.ClearGlass)
        assertNotNull(changed.tintColorFilter())
    }

    @Test
    fun tintMatrixIsIdentityAtZeroOpacityAndLerpsAtFullOpacity() {
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        assertArrayEquals(identity, ColorMatrix(identity).values, 0f)
        assertArrayEquals(identity, GlassStyle(tintOpacity = 0f).tintColorMatrix().values, 0f)

        val tinted = GlassStyle(tintColor = Color.Red, tintOpacity = 1f).tintColorMatrix().values
        assertEquals(0f, tinted[0], 0f) // R' = tint.red
        assertEquals(1f, tinted[4], 0f)
        assertEquals(0f, tinted[6], 0f) // G' has no red contribution
        assertEquals(1f, tinted[18], 0f) // alpha pass-through
    }

    private fun assertTrueNonNegative(value: Float) {
        org.junit.Assert.assertTrue(value >= 0f)
    }
}
