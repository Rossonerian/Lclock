package app.lclock.design.glass

import androidx.compose.runtime.compositionLocalOf

/**
 * Capability tier for glass rendering. Declared high-to-low; [capabilityRank] makes the
 * ordering explicit so overrides can only ever downgrade, never request unsupported effects.
 */
enum class GlassTier(val capabilityRank: Int, val label: String) {
    FULL(2, "Full"),       // API 33+: lens refraction, chromatic dispersion, blur, tint, highlights.
    REDUCED(1, "Reduced"), // API 31-32 or battery saver: blur + tint + highlight, no lens.
    MINIMAL(0, "Minimal"), // API <31: plain translucent surface with opaque-enough text contrast.
}

val LocalGlassTier = compositionLocalOf { GlassTier.MINIMAL }

/**
 * Pure tier decision. No Android types here so the whole truth table is JVM-testable.
 *
 * Capability ceiling:
 * - FULL requires SDK 33+ AND render effects AND runtime shaders (library
 *   `androidMain/Platform.kt:6-10`: RenderEffect >= S/31, RuntimeShader >= TIRAMISU/33).
 * - REDUCED requires SDK 31+ AND render effects (blur/tint/colour-filter path).
 * - Otherwise MINIMAL.
 *
 * Battery saver lowers FULL to REDUCED (REDUCED and MINIMAL are unchanged). A [userOverride]
 * is honoured only at or below the ceiling — it can choose less glass, never more than the
 * device can render.
 */
fun resolveTier(
    sdkInt: Int,
    renderEffectSupported: Boolean,
    runtimeShaderSupported: Boolean,
    batterySaver: Boolean,
    userOverride: GlassTier? = null,
): GlassTier {
    val capability = when {
        sdkInt >= 33 && renderEffectSupported && runtimeShaderSupported -> GlassTier.FULL
        sdkInt >= 31 && renderEffectSupported -> GlassTier.REDUCED
        else -> GlassTier.MINIMAL
    }
    val ceiling =
        if (batterySaver && capability == GlassTier.FULL) GlassTier.REDUCED else capability
    return when {
        userOverride == null -> ceiling
        userOverride.capabilityRank <= ceiling.capabilityRank -> userOverride
        else -> ceiling
    }
}
