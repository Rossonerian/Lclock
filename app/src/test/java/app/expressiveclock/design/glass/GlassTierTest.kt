package app.expressiveclock.design.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassTierTest {

    // Hand-written from the platform contracts (API 31 = blur, API 33 = shader, battery caps
    // FULL at REDUCED). These literals are deliberately NOT re-derived from resolveTier's rules:
    // the oracle must be independent of the implementation it checks.
    // Override column order: [null, MINIMAL, REDUCED, FULL].
    private val overrideColumns = listOf(null, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.FULL)

    private val pinnedTruthTable: Map<Int, List<Pair<Boolean, List<GlassTier>>>> = mapOf(
        26 to listOf(
            false to listOf(GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL),
            true to listOf(GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL),
        ),
        30 to listOf(
            false to listOf(GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL),
            true to listOf(GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL, GlassTier.MINIMAL),
        ),
        31 to listOf(
            false to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
            true to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
        ),
        32 to listOf(
            false to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
            true to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
        ),
        33 to listOf(
            false to listOf(GlassTier.FULL, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.FULL),
            true to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
        ),
        34 to listOf(
            false to listOf(GlassTier.FULL, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.FULL),
            true to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
        ),
        35 to listOf(
            false to listOf(GlassTier.FULL, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.FULL),
            true to listOf(GlassTier.REDUCED, GlassTier.MINIMAL, GlassTier.REDUCED, GlassTier.REDUCED),
        ),
    )

    @Test
    fun fullTruthTableAcrossSdkBatteryAndOverride() {
        pinnedTruthTable.forEach { (sdk, batteries) ->
            batteries.forEach { (battery, pinned) ->
                overrideColumns.forEachIndexed { column, override ->
                    val actual = resolveTier(
                        sdkInt = sdk,
                        renderEffectSupported = sdk >= 31,
                        runtimeShaderSupported = sdk >= 33,
                        batterySaver = battery,
                        userOverride = override,
                    )
                    assertEquals("sdk=$sdk battery=$battery override=$override", pinned[column], actual)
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
