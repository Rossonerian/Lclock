package app.lclock.ui.screens

import app.lclock.core.Alarm
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

data class AlarmSummary(
    val lead: String,
    val big: String,
    val next: String,
)

fun formatRingCountdown(duration: Duration): String {
    val totalMinutes = duration.toMinutes().coerceAtLeast(0L)
    if (totalMinutes == 0L) return "Less than a minute"
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes / 60L) % 24L
    val minutes = totalMinutes % 60L
    return buildList {
        if (days > 0L) add("$days d")
        if (hours > 0L) add("$hours h")
        if (minutes > 0L) add("$minutes min")
    }.joinToString(" ")
}

fun formatNextAlarmDay(
    nowDate: LocalDate,
    targetDate: LocalDate,
    locale: Locale = Locale.getDefault(),
): String = when (targetDate) {
    nowDate -> "today"
    nowDate.plusDays(1) -> "tomorrow"
    else -> targetDate.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
}

fun buildAlarmSummary(
    alarms: List<Alarm>,
    now: ZonedDateTime,
    use24h: Boolean,
    locale: Locale = Locale.getDefault(),
): AlarmSummary {
    val nextPair = alarms
        .mapNotNull { alarm -> alarm.nextFire(now)?.let { alarm to it } }
        .minByOrNull { it.second }
        ?: return AlarmSummary(
            lead = "Nothing will ring",
            big = "All off",
            next = "Turn on an alarm to set it",
        )

    val (alarm, nextFire) = nextPair
    val countdown = formatRingCountdown(Duration.between(now, nextFire))
    val dayWord = formatNextAlarmDay(now.toLocalDate(), nextFire.toLocalDate(), locale)
    val timePattern = if (use24h) "HH:mm" else "h:mm a"
    val timeText = nextFire.format(DateTimeFormatter.ofPattern(timePattern, locale))
    val label = alarm.label.trim()
    val nextLine = if (label.isNotEmpty()) {
        "$label, $dayWord at $timeText"
    } else {
        val capitalizedDay = dayWord.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
        "$capitalizedDay at $timeText"
    }

    return AlarmSummary(
        lead = "Rings in",
        big = countdown,
        next = nextLine,
    )
}
