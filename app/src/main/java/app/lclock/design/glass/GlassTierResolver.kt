package app.lclock.design.glass

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported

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
