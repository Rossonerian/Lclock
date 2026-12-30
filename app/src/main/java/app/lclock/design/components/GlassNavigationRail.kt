package app.lclock.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.lclock.design.glass.GlassStyle
import app.lclock.design.glass.GlassTier
import app.lclock.design.glass.LocalGlassStyle
import app.lclock.design.glass.LocalGlassTier
import app.lclock.design.glass.LocalSolidGlass
import app.lclock.design.theme.LocalIsDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

data class GlassRailItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/**
 * Vertical Liquid Glass navigation rail for two-pane windows.
 * Samples the shared background-only [backdrop] and honors [GlassTier] fallbacks.
 */
@Composable
fun GlassNavigationRail(
    items: List<GlassRailItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    style: GlassStyle = LocalGlassStyle.current,
    tier: GlassTier = LocalGlassTier.current,
    hapticsEnabled: Boolean = true,
) {
    val isDark = LocalIsDarkTheme.current
    val solidGlass = LocalSolidGlass.current
    val effectiveTier = clampGlassTier(tier, LocalGlassTier.current)
    val haptics = LocalHapticFeedback.current

    val containerColor = if (isDark) {
        Color(0xFF141518).copy(alpha = (style.surfaceOpacity + 0.14f).coerceIn(0.32f, 0.72f))
    } else {
        Color(0xFFFAFAFC).copy(alpha = (style.surfaceOpacity + 0.22f).coerceIn(0.45f, 0.80f))
    }
    val rimColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    val surfaceModifier = if (effectiveTier == GlassTier.MINIMAL) {
        val minimalBg = if (solidGlass) {
            MaterialTheme.colorScheme.surface
        } else {
            containerColor.copy(alpha = if (isDark) 0.88f else 0.92f)
        }
        Modifier
            .clip(Capsule())
            .background(minimalBg)
            .border(1.dp, rimColor, Capsule())
    } else {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                blur(style.blurRadius.toPx().coerceAtLeast(8.dp.toPx()))
                if (effectiveTier == GlassTier.FULL && style.refractionHeight > 0.dp) {
                    lens(
                        refractionHeight = style.refractionHeight.toPx().coerceAtLeast(16.dp.toPx()),
                        refractionAmount = style.refractionAmount.toPx().coerceAtLeast(22.dp.toPx()),
                        chromaticAberration = style.chromaticAberration,
                    )
                }
            },
            highlight = {
                Highlight.Default.copy(alpha = style.highlightAlpha.coerceIn(0.25f, 0.85f))
            },
            shadow = {
                Shadow(
                    radius = 14.dp,
                    color = Color.Black.copy(alpha = if (isDark) 0.36f else 0.10f),
                )
            },
            onDrawSurface = { drawRect(containerColor) },
        )
    }

    Column(
        modifier = modifier
            .then(surfaceModifier)
            .width(76.dp)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            val itemBg = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f)
            } else {
                Color.Transparent
            }
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(itemBg)
                    .semantics(mergeDescendants = true) {
                        contentDescription = item.label
                        selected = isSelected
                    }
                    .clickable(
                        role = Role.Tab,
                        onClick = {
                            if (!isSelected) {
                                if (hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(index)
                            }
                        },
                    )
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
