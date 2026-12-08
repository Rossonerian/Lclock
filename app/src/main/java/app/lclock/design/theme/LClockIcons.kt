package app.lclock.design.theme

import androidx.compose.ui.graphics.vector.ImageVector
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Alarm
import com.adamglin.phosphoricons.fill.Bell
import com.adamglin.phosphoricons.fill.Clock
import com.adamglin.phosphoricons.fill.Hourglass
import com.adamglin.phosphoricons.fill.Moon
import com.adamglin.phosphoricons.fill.Pause
import com.adamglin.phosphoricons.fill.Play
import com.adamglin.phosphoricons.fill.Sun
import com.adamglin.phosphoricons.fill.Timer
import com.adamglin.phosphoricons.regular.Alarm
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.Backspace
import com.adamglin.phosphoricons.regular.Bell
import com.adamglin.phosphoricons.regular.BellSlash
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.CaretUp
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Clock
import com.adamglin.phosphoricons.regular.DotsSixVertical
import com.adamglin.phosphoricons.regular.Flag
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.Globe
import com.adamglin.phosphoricons.regular.Hourglass
import com.adamglin.phosphoricons.regular.Keyboard
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.adamglin.phosphoricons.regular.Moon
import com.adamglin.phosphoricons.regular.Pause
import com.adamglin.phosphoricons.regular.Play
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.SpeakerHigh
import com.adamglin.phosphoricons.regular.Sun
import com.adamglin.phosphoricons.regular.Timer
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.Warning
import com.adamglin.phosphoricons.regular.X

/**
 * Centralized Phosphor icon registry (MIT) replacing `material-icons-extended`.
 * Selected tabs use Fill icons; inactive/utility chrome use Regular icons.
 */
object LClockIcons {
    val ClockRegular: ImageVector get() = PhosphorIcons.Regular.Clock
    val ClockFill: ImageVector get() = PhosphorIcons.Fill.Clock
    val AlarmRegular: ImageVector get() = PhosphorIcons.Regular.Alarm
    val AlarmFill: ImageVector get() = PhosphorIcons.Fill.Alarm
    val TimerRegular: ImageVector get() = PhosphorIcons.Regular.Hourglass
    val TimerFill: ImageVector get() = PhosphorIcons.Fill.Hourglass
    val StopwatchRegular: ImageVector get() = PhosphorIcons.Regular.Timer
    val StopwatchFill: ImageVector get() = PhosphorIcons.Fill.Timer

    val Settings: ImageVector get() = PhosphorIcons.Regular.Gear
    val Plus: ImageVector get() = PhosphorIcons.Regular.Plus
    val Close: ImageVector get() = PhosphorIcons.Regular.X
    val Check: ImageVector get() = PhosphorIcons.Regular.Check
    val Trash: ImageVector get() = PhosphorIcons.Regular.Trash
    val Search: ImageVector get() = PhosphorIcons.Regular.MagnifyingGlass
    val Backspace: ImageVector get() = PhosphorIcons.Regular.Backspace

    val PlayFill: ImageVector get() = PhosphorIcons.Fill.Play
    val PauseFill: ImageVector get() = PhosphorIcons.Fill.Pause
    val Play: ImageVector get() = PhosphorIcons.Regular.Play
    val Pause: ImageVector get() = PhosphorIcons.Regular.Pause
    val Flag: ImageVector get() = PhosphorIcons.Regular.Flag
    val Reset: ImageVector get() = PhosphorIcons.Regular.ArrowCounterClockwise

    val Sun: ImageVector get() = PhosphorIcons.Regular.Sun
    val SunFill: ImageVector get() = PhosphorIcons.Fill.Sun
    val Moon: ImageVector get() = PhosphorIcons.Regular.Moon
    val MoonFill: ImageVector get() = PhosphorIcons.Fill.Moon
    val Globe: ImageVector get() = PhosphorIcons.Regular.Globe

    val DragHandle: ImageVector get() = PhosphorIcons.Regular.DotsSixVertical
    val Bell: ImageVector get() = PhosphorIcons.Regular.Bell
    val BellFill: ImageVector get() = PhosphorIcons.Fill.Bell
    val BellSlash: ImageVector get() = PhosphorIcons.Regular.BellSlash
    val SpeakerHigh: ImageVector get() = PhosphorIcons.Regular.SpeakerHigh
    val Keyboard: ImageVector get() = PhosphorIcons.Regular.Keyboard
    val Back: ImageVector get() = PhosphorIcons.Regular.CaretLeft
    val Forward: ImageVector get() = PhosphorIcons.Regular.CaretRight
    val ChevronUp: ImageVector get() = PhosphorIcons.Regular.CaretUp
    val ChevronDown: ImageVector get() = PhosphorIcons.Regular.CaretDown
    val Warning: ImageVector get() = PhosphorIcons.Regular.Warning
}
