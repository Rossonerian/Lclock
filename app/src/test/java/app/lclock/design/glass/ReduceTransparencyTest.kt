package app.lclock.design.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class ReduceTransparencyTest {

    @Test
    fun effectiveGlassTierReturnsDeviceTierWhenNeitherFlagIsSet() {
        for (tier in GlassTier.entries) {
            assertEquals(
                tier,
                effectiveGlassTier(
                    deviceTier = tier,
                    reduceTransparency = false,
                    highContrast = false,
                ),
            )
        }
    }

    @Test
    fun effectiveGlassTierReturnsMinimalWhenReduceTransparencyIsTrue() {
        for (tier in GlassTier.entries) {
            assertEquals(
                GlassTier.MINIMAL,
                effectiveGlassTier(
                    deviceTier = tier,
                    reduceTransparency = true,
                    highContrast = false,
                ),
            )
        }
    }

    @Test
    fun effectiveGlassTierReturnsMinimalWhenHighContrastIsTrue() {
        for (tier in GlassTier.entries) {
            assertEquals(
                GlassTier.MINIMAL,
                effectiveGlassTier(
                    deviceTier = tier,
                    reduceTransparency = false,
                    highContrast = true,
                ),
            )
        }
    }

    @Test
    fun effectiveGlassTierReturnsMinimalWhenBothFlagsAreTrue() {
        for (tier in GlassTier.entries) {
            assertEquals(
                GlassTier.MINIMAL,
                effectiveGlassTier(
                    deviceTier = tier,
                    reduceTransparency = true,
                    highContrast = true,
                ),
            )
        }
    }
}
