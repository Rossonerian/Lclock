package app.expressiveclock.design.glass

import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassPresetTest {

    private data class EffectSignature(
        val blur: Dp,
        val refractionHeight: Dp,
        val refractionAmount: Dp,
        val depth: Boolean,
        val chromatic: Boolean,
        val highlightWidth: Dp,
        val highlightAlpha: Float,
        val innerRadius: Dp,
        val innerAlpha: Float,
        val shadowRadius: Dp,
        val shadowAlpha: Float,
        val tintOpacity: Float,
        val surfaceOpacity: Float,
    )

    private fun GlassStyle.signature() = EffectSignature(
        blur = blurRadius,
        refractionHeight = refractionHeight,
        refractionAmount = refractionAmount,
        depth = depthEffect,
        chromatic = chromaticAberration,
        highlightWidth = highlightWidth,
        highlightAlpha = highlightAlpha,
        innerRadius = innerShadowRadius,
        innerAlpha = innerShadowAlpha,
        shadowRadius = shadowRadius,
        shadowAlpha = shadowAlpha,
        tintOpacity = tintOpacity,
        surfaceOpacity = surfaceOpacity,
    )

    @Test
    fun presetsDifferInRealEffectParametersNotOnlyColour() {
        val signatures = GlassPresets.all.map { it.signature() }
        assertEquals(4, signatures.toSet().size)
        // No two presets differ by tint colour alone.
        GlassPresets.all.forEachIndexed { i, first ->
            GlassPresets.all.forEachIndexed { j, second ->
                if (i == j) return@forEachIndexed
                assertFalse(
                    "$i and $j only differ in colour",
                    first.copy(tintColor = second.tintColor) == second,
                )
            }
        }
    }

    @Test
    fun clearGlassIsTransparentWithBrightEdges() {
        val style = GlassPresets.ClearGlass
        assertTrue(style.surfaceOpacity < 0.15f)
        assertTrue(style.tintOpacity < 0.10f)
        assertTrue(style.highlightAlpha >= 0.6f)
        assertTrue(style.refractionAmount.value > 0f)
        assertFalse(style.chromaticAberration)
    }

    @Test
    fun softFrostDiffusesMoreAndRestrainsHighlights() {
        val soft = GlassPresets.SoftFrost
        val clear = GlassPresets.ClearGlass
        assertTrue(soft.blurRadius > clear.blurRadius)
        assertTrue(soft.highlightAlpha < clear.highlightAlpha)
        assertTrue(soft.surfaceOpacity > clear.surfaceOpacity)
        assertTrue(soft.refractionAmount < clear.refractionAmount)
    }

    @Test
    fun smokedGlassIsDarkWithDeeperShadow() {
        val smoked = GlassPresets.SmokedGlass
        assertTrue(smoked.tintColor.red < 0.1f)
        assertTrue(smoked.tintColor.green < 0.1f)
        assertTrue(smoked.tintColor.blue < 0.1f)
        assertTrue(smoked.tintOpacity > 0.5f)
        assertTrue(smoked.shadowRadius > GlassPresets.ClearGlass.shadowRadius)
        assertTrue(smoked.shadowAlpha > GlassPresets.ClearGlass.shadowAlpha)
        assertTrue(smoked.highlightAlpha < GlassPresets.ClearGlass.highlightAlpha)
    }

    @Test
    fun prismaticUsesStrongerRefractionAndVerifiedChromaticDispersion() {
        val prismatic = GlassPresets.Prismatic
        assertTrue(prismatic.refractionHeight > GlassPresets.ClearGlass.refractionHeight)
        assertTrue(prismatic.refractionAmount > GlassPresets.ClearGlass.refractionAmount)
        assertTrue(prismatic.chromaticAberration)
        // Dispersion is a library feature but only for FULL tier; other presets stay monochrome.
        assertEquals(listOf(false, false, false), GlassPresets.all.take(3).map { it.chromaticAberration })
        assertTrue(prismatic.highlightAlpha > GlassPresets.SoftFrost.highlightAlpha)
    }
}
