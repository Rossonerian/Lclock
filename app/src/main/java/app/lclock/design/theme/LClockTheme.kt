package app.lclock.design.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import app.lclock.data.DarkMode
import app.lclock.data.ThemeSettings
import app.lclock.ui.theme.Palette
import app.lclock.ui.theme.clockTypography

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsAmoledTheme = staticCompositionLocalOf { false }

fun Palette.toLClockAccent(): LClockAccent = when (this) {
    Palette.CONCEPT, Palette.LAGOON, Palette.AZURE -> LClockAccent.BLUE
    Palette.FOREST -> LClockAccent.EMERALD
    Palette.EMBER, Palette.CITRON -> LClockAccent.AMBER
    Palette.CORAL, Palette.FUCHSIA -> LClockAccent.ROSE
    Palette.VIOLET -> LClockAccent.VIOLET
}

@Composable
fun LClockTheme(
    settings: ThemeSettings = ThemeSettings(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.darkMode) {
        DarkMode.SYSTEM -> systemDark
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val isAmoled = isDark && settings.amoledBlack
    val context = LocalContext.current
    val accent = settings.palette.toLClockAccent()
    val colorScheme = resolveLClockColorScheme(context, settings.dynamicColor, isDark, isAmoled, accent)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalIsAmoledTheme provides isAmoled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = clockTypography(),
            content = content,
        )
    }
}

private fun resolveLClockColorScheme(
    context: Context,
    dynamicColor: Boolean,
    isDark: Boolean,
    isAmoled: Boolean,
    accent: LClockAccent,
): ColorScheme {
    val base = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (isDark) {
        darkColorScheme(
            primary = accent.dark,
            onPrimary = Color.Black,
            primaryContainer = lerp(LClockColors.DarkCard, accent.dark, 0.22f),
            onPrimaryContainer = LClockColors.DarkInk,
            secondary = accent.dark,
            background = LClockColors.DarkCanvas,
            onBackground = LClockColors.DarkInk,
            surface = LClockColors.DarkCard,
            onSurface = LClockColors.DarkInk,
            surfaceVariant = LClockColors.DarkCardElevated,
            onSurfaceVariant = LClockColors.DarkInkMuted,
            outline = LClockColors.DarkDivider,
            error = LClockColors.DestructiveDark,
            onError = Color(0xFF3A0905),
        )
    } else {
        lightColorScheme(
            primary = accent.light,
            onPrimary = Color.White,
            primaryContainer = lerp(LClockColors.LightCard, accent.light, 0.14f),
            onPrimaryContainer = LClockColors.LightInk,
            secondary = accent.light,
            background = LClockColors.LightCanvas,
            onBackground = LClockColors.LightInk,
            surface = LClockColors.LightCard,
            onSurface = LClockColors.LightInk,
            surfaceVariant = LClockColors.LightCardMuted,
            onSurfaceVariant = LClockColors.LightInkMuted,
            outline = LClockColors.LightDivider,
            error = LClockColors.DestructiveLight,
            onError = Color.White,
        )
    }

    return when {
        isAmoled -> base.copy(
            background = LClockColors.AmoledCanvas,
            surface = Color(0xFF101114),
            surfaceContainerLowest = LClockColors.AmoledCanvas,
            surfaceContainerLow = Color(0xFF0C0C0E),
            surfaceContainer = Color(0xFF161618),
            surfaceContainerHigh = Color(0xFF1E1E21),
        )
        isDark -> base.copy(
            background = LClockColors.DarkCanvas,
            surface = LClockColors.DarkCard,
        )
        else -> base.copy(
            background = LClockColors.LightCanvas,
            surface = LClockColors.LightCard,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
