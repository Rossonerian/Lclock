package app.lclock.design.glass

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported

/** True when glass fills must be fully opaque (e.g., Reduce Transparency or High Contrast). */
val LocalSolidGlass = compositionLocalOf { false }

/**
 * Pure effective tier decision combining device capability with user/system transparency flags.
 * Returns [GlassTier.MINIMAL] when either [reduceTransparency] or [highContrast] is true,
 * otherwise [deviceTier].
 */
fun effectiveGlassTier(
    deviceTier: GlassTier,
    reduceTransparency: Boolean,
    highContrast: Boolean,
): GlassTier = if (reduceTransparency || highContrast) GlassTier.MINIMAL else deviceTier

/**
 * Checks whether the system high-contrast text/UI mode is active (API 34+: `UiModeManager.contrast >= 0.5f`).
 */
fun isHighContrastEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager ?: return false
    return uiModeManager.contrast >= 0.5f
}

/**
 * Android-dependent capability probe. Kept separate from the pure [resolveTier] so the truth
 * table stays testable on the JVM. Battery-saver state is sampled each composition; dynamic
 * updates can be wired to a broadcast receiver in a later task without touching the pure rule.
 */
fun resolveGlassTierForContext(context: Context, userOverride: GlassTier? = null): GlassTier {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return resolveTier(
        sdkInt = Build.VERSION.SDK_INT,
        renderEffectSupported = isRenderEffectSupported(),
        runtimeShaderSupported = isRuntimeShaderSupported(),
        batterySaver = powerManager?.isPowerSaveMode == true,
        userOverride = userOverride,
    )
}

fun resolveGlassTier(context: Context, userOverride: GlassTier? = null): GlassTier =
    resolveGlassTierForContext(context, userOverride)

/** Read the current tier from the host device. */
@Composable
fun rememberGlassTier(userOverride: GlassTier? = null): GlassTier =
    resolveGlassTierForContext(LocalContext.current, userOverride)
