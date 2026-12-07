package app.expressiveclock.design.components

import app.expressiveclock.design.glass.GlassTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassTierClampTest {

    @Test
    fun requestedTierCanOnlyDowngrade() {
        val cases = listOf(
            Triple(GlassTier.FULL, GlassTier.FULL, GlassTier.FULL),
            Triple(GlassTier.FULL, GlassTier.REDUCED, GlassTier.REDUCED),
            Triple(GlassTier.FULL, GlassTier.MINIMAL, GlassTier.MINIMAL),
            Triple(GlassTier.REDUCED, GlassTier.FULL, GlassTier.REDUCED),
            Triple(GlassTier.REDUCED, GlassTier.REDUCED, GlassTier.REDUCED),
            Triple(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.MINIMAL),
            Triple(GlassTier.MINIMAL, GlassTier.FULL, GlassTier.MINIMAL),
            Triple(GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.MINIMAL),
            Triple(GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL),
        )
        cases.forEach { (requested, device, expected) ->
            assertEquals("requested=$requested device=$device", expected, clampGlassTier(requested, device))
        }
    }

    @Test
    fun nullRequestUsesDeviceTier() {
        GlassTier.entries.forEach { device ->
            assertEquals(device, clampGlassTier(null, device))
        }
    }

    @Test
    fun resultNeverExceedsDeviceCapability() {
        GlassTier.entries.forEach { requested ->
            GlassTier.entries.forEach { device ->
                assertTrue(
                    "requested=$requested device=$device",
                    clampGlassTier(requested, device).capabilityRank <= device.capabilityRank,
                )
            }
        }
    }
}
