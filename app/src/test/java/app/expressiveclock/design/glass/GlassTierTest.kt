package app.expressiveclock.design.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassTierTest {

    private fun expected(sdk: Int, battery: Boolean, override: GlassTier?): GlassTier {
        val capability = when {
            sdk >= 33 -> GlassTier.FULL
            sdk >= 31 -> GlassTier.REDUCED
            else -> GlassTier.MINIMAL
        }
        val ceiling =
            if (battery && capability == GlassTier.FULL) GlassTier.REDUCED else capability
        return when (override) {
            null -> ceiling
            GlassTier.MINIMAL -> GlassTier.MINIMAL
            GlassTier.REDUCED ->
                if (ceiling.capabilityRank >= GlassTier.REDUCED.capabilityRank) GlassTier.REDUCED
                else ceiling
            GlassTier.FULL -> ceiling
        }
    }

    @Test
    fun fullTruthTableAcrossSdkBatteryAndOverride() {
        val overrides = listOf(null, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.FULL)
        for (sdk in listOf(26, 30, 31, 32, 33, 34, 35)) {
            for (battery in listOf(false, true)) {
                for (override in overrides) {
                    val actual = resolveTier(
                        sdkInt = sdk,
                        renderEffectSupported = sdk >= 31,
                        runtimeShaderSupported = sdk >= 33,
                        batterySaver = battery,
                        userOverride = override,
                    )
                    assertEquals(
                        "sdk=$sdk battery=$battery override=$override",
                        expected(sdk, battery, override),
                        actual,
                    )
                }
            }
        }
    }

    @Test
    fun fixedCapabilityCellsMatchLibraryPlatformContracts() {
        assertEquals(GlassTier.MINIMAL, resolveTier(26, false, false, false))
        assertEquals(GlassTier.MINIMAL, resolveTier(30, false, false, false))
        // Lying capability flags cannot raise a pre-31 device above MINIMAL.
        assertEquals(GlassTier.MINIMAL, resolveTier(30, true, true, false))
        assertEquals(GlassTier.REDUCED, resolveTier(31, true, false, false))
        assertEquals(GlassTier.REDUCED, resolveTier(32, true, true, false))
        assertEquals(GlassTier.FULL, resolveTier(33, true, true, false))
        assertEquals(GlassTier.FULL, resolveTier(35, true, true, false))
        // Battery saver caps FULL at REDUCED; missing runtime shader caps FULL likewise.
        assertEquals(GlassTier.REDUCED, resolveTier(35, true, true, true))
        assertEquals(GlassTier.REDUCED, resolveTier(35, true, false, false))
        assertEquals(GlassTier.MINIMAL, resolveTier(35, false, true, false))
    }

    @Test
    fun userOverrideCanOnlyDowngrade() {
        assertEquals(GlassTier.MINIMAL, resolveTier(35, true, true, false, GlassTier.MINIMAL))
        assertEquals(GlassTier.REDUCED, resolveTier(35, true, true, false, GlassTier.REDUCED))
        assertEquals(GlassTier.FULL, resolveTier(35, true, true, false, GlassTier.FULL))
        assertEquals(GlassTier.REDUCED, resolveTier(31, true, false, false, GlassTier.FULL))
        assertEquals(GlassTier.MINIMAL, resolveTier(26, false, false, false, GlassTier.FULL))
        assertEquals(GlassTier.REDUCED, resolveTier(35, true, true, true, GlassTier.FULL))
    }
}
