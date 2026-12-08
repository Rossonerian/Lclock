package app.lclock.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Spacing and Apple-guided palette tokens for Liquid Glass Clock V1.
 * Follows the `apple` gallery-restraint design system: crisp ink contrast,
 * restrained neutral canvases, and a single primary interactive accent.
 */
object LClockSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val section = 40.dp
    val dockBottomClearance = 104.dp
}

object LClockRadius {
    val sm = 12.dp
    val md = 18.dp
    val lg = 24.dp
    val xl = 28.dp
}

enum class LClockAccent(val label: String, val light: Color, val dark: Color) {
    BLUE("Apple Blue", Color(0xFF0066CC), Color(0xFF2997FF)),
    EMERALD("Emerald", Color(0xFF1A8D48), Color(0xFF30D158)),
    AMBER("Amber", Color(0xFFC26D00), Color(0xFFFF9F0A)),
    ROSE("Rose", Color(0xFFD62839), Color(0xFFFF453A)),
    VIOLET("Violet", Color(0xFF6E44D9), Color(0xFFBF5AF2)),
}

object LClockColors {
    val LightCanvas = Color(0xFFF5F5F7)
    val LightCard = Color(0xFFFFFFFF)
    val LightCardMuted = Color(0xFFEBEBF0)
    val LightInk = Color(0xFF1D1D1F)
    val LightInkMuted = Color(0xFF6E6E73)
    val LightDivider = Color(0xFFE5E5EA)

    val DarkCanvas = Color(0xFF0A0B0E)
    val AmoledCanvas = Color(0xFF000000)
    val DarkCard = Color(0xFF1C1C1E)
    val DarkCardElevated = Color(0xFF2C2C2E)
    val DarkInk = Color(0xFFFFFFFF)
    val DarkInkMuted = Color(0xFF98989D)
    val DarkDivider = Color(0xFF2C2C2E)

    val SuccessLight = Color(0xFF34C759)
    val SuccessDark = Color(0xFF30D158)
    val WarningLight = Color(0xFFC26D00)
    val WarningDark = Color(0xFFFF9F0A)
    val DestructiveLight = Color(0xFFD62839)
    val DestructiveDark = Color(0xFFFF453A)
}

object LClockTypography {
    val HeroDisplay = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 68.sp,
        lineHeight = 72.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    )
    val DisplayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    )
    val AlarmTime = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    )
    val SectionTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    )
    val BodyStrong = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )
    val Body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    )
    val Caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    )
}
