package app.expressiveclock.design.components

import app.expressiveclock.design.glass.GlassTier

/**
 * The effective glass tier is the lower of the requested tier and the device capability tier:
 * a subtree may ask for less glass, never more than the device can render. `null` means "no
 * request", so the device tier stands.
 *
 * Pure (no Android/Compose types) so every consumer shares one JVM-testable downgrade-only
 * clamp; the pure resolver in design/glass stays untouched. Tiers are ordered by
 * [GlassTier.capabilityRank]: FULL > REDUCED > MINIMAL.
 */
fun clampGlassTier(requested: GlassTier?, deviceTier: GlassTier): GlassTier =
    when {
        requested == null -> deviceTier
        requested.capabilityRank <= deviceTier.capabilityRank -> requested
        else -> deviceTier
    }
