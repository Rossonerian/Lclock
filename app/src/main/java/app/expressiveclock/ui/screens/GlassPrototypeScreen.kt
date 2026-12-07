package app.expressiveclock.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.expressiveclock.data.DarkMode
import app.expressiveclock.data.ThemeSettings
import app.expressiveclock.design.components.GlassBackgroundField
import app.expressiveclock.design.components.GlassButton
import app.expressiveclock.design.components.GlassDock
import app.expressiveclock.design.components.GlassIconButton
import app.expressiveclock.design.components.GlassSurface
import app.expressiveclock.design.components.LocalGlassTier
import app.expressiveclock.design.glass.GlassDebugOverlay
import app.expressiveclock.design.glass.GlassPresets
import app.expressiveclock.design.glass.GlassTier
import app.expressiveclock.design.glass.ProvideGlassStyle
import app.expressiveclock.design.glass.rememberGlassTier
import app.expressiveclock.ui.theme.ClockTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Debug prototype for the V0 glass system (brief §4).
 *
 * Exactly ONE [rememberLayerBackdrop] exists here. [layerBackdrop] is applied to a Box that holds
 * ONLY [GlassBackgroundField]; the glass controls are siblings of that Box, never its children.
 * Sampling glass cannot therefore be captured into its own backdrop (a circular layer dependency
 * that crashed native layer preparation). Nothing uses a translucent Material card to fake glass.
 */
@Composable
fun GlassPrototypeScreen(onExit: () -> Unit = {}) {
    var presetIndex by rememberSaveable { mutableIntStateOf(1) }
    var tierIndex by rememberSaveable { mutableIntStateOf(0) }
    var themeIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedDock by rememberSaveable { mutableIntStateOf(0) }
    var showSheet by rememberSaveable { mutableStateOf(false) }

    val backdrop = rememberLayerBackdrop()
    val presetNames = listOf("Clear", "SoftFrost", "Smoked", "Prismatic")
    val tierChoices: List<GlassTier?> = listOf(null, GlassTier.FULL, GlassTier.REDUCED, GlassTier.MINIMAL)
    val tierLabels = listOf("Auto", "Full", "Reduced", "Minimal")
    val tierOverride = tierChoices[tierIndex]
    // resolveTier already clamps the requested override to the device ceiling, so this is the
    // EFFECTIVE tier. Provide that (not the raw request) and show it in the overlay; GlassSurface
    // additionally clamps for every other consumer, so rendering can never exceed capability.
    val effectiveTier = rememberGlassTier(tierOverride)
    val themeSettings = ThemeSettings(
        darkMode = when (themeIndex) {
            1 -> DarkMode.LIGHT
            2 -> DarkMode.DARK
            else -> DarkMode.SYSTEM
        },
    )

    ClockTheme(themeSettings) {
        ProvideGlassStyle(GlassPresets.all[presetIndex]) {
            CompositionLocalProvider(LocalGlassTier provides effectiveTier) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                        GlassBackgroundField(Modifier.fillMaxSize())
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassDebugOverlay(tier = effectiveTier, presetName = presetNames[presetIndex])
                            Spacer(Modifier.weight(1f))
                            GlassIconButton(
                                icon = Icons.Outlined.Close,
                                label = "Exit glass prototype",
                                onClick = onExit,
                                backdrop = backdrop,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Liquid Glass · V0", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "One LayerBackdrop, sampled by every surface below",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(12.dp))

                        Text("Preset", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presetNames.forEachIndexed { index, name ->
                                GlassButton(
                                    label = name,
                                    onClick = { presetIndex = index },
                                    backdrop = backdrop,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        Text("Tier override", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            tierLabels.forEachIndexed { index, name ->
                                FilterChip(
                                    selected = tierIndex == index,
                                    onClick = { tierIndex = index },
                                    label = { Text(name) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        Text("Theme", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("System", "Light", "Dark").forEachIndexed { index, name ->
                                FilterChip(
                                    selected = themeIndex == index,
                                    onClick = { themeIndex = index },
                                    label = { Text(name) },
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (showSheet) {
                                GlassSurface(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(28.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp),
                                ) {
                                    Column(Modifier.padding(20.dp)) {
                                        Text("Glass sheet", style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "This card, the dock and the controls all sample the same backdrop layer.",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            GlassButton(
                                                label = "Close sheet",
                                                onClick = { showSheet = false },
                                                backdrop = backdrop,
                                            )
                                            GlassButton(
                                                label = "Disabled",
                                                onClick = {},
                                                enabled = false,
                                                backdrop = backdrop,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    GlassButton(
                                        label = "Open glass sheet",
                                        onClick = { showSheet = true },
                                        backdrop = backdrop,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        GlassIconButton(
                                            icon = Icons.Outlined.Favorite,
                                            label = "Favourite",
                                            onClick = {},
                                            backdrop = backdrop,
                                        )
                                        GlassIconButton(
                                            icon = Icons.Outlined.Star,
                                            label = "Disabled icon button",
                                            onClick = {},
                                            enabled = false,
                                            backdrop = backdrop,
                                        )
                                        GlassIconButton(
                                            icon = Icons.Outlined.LightMode,
                                            label = "Switch to light theme",
                                            onClick = { themeIndex = 1 },
                                            backdrop = backdrop,
                                        )
                                        GlassIconButton(
                                            icon = Icons.Outlined.Contrast,
                                            label = "Switch to dark theme",
                                            onClick = { themeIndex = 2 },
                                            backdrop = backdrop,
                                        )
                                    }
                                }
                            }
                        }

                        GlassDock(
                            backdrop = backdrop,
                            selectedIndex = selectedDock,
                            onSelect = { selectedDock = it },
                        )
                    }
                }
            }
        }
    }
}
