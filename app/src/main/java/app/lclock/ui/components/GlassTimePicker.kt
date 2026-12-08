package app.lclock.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.lclock.design.theme.LClockIcons
import app.lclock.design.theme.LClockRadius
import app.lclock.design.theme.LClockTypography
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

/**
 * Tactile Liquid Glass time picker supporting both quick +/- steppers and direct keyboard input
 * for accessibility (TalkBack) and speed.
 */
@Composable
fun GlassTimePicker(
    hour24: Int,
    minute: Int,
    is24Hour: Boolean,
    onHour24Change: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var keyboardMode by remember { mutableStateOf(false) }
    val isPm = hour24 >= 12
    val displayHour = if (is24Hour) hour24 else ((hour24 % 12).takeIf { it != 0 } ?: 12)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Time", style = LClockTypography.Caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(
                onClick = { keyboardMode = !keyboardMode },
                modifier = Modifier
                    .size(40.dp)
                    .semantics {
                        contentDescription = if (keyboardMode) "Switch to stepper time picker" else "Switch to keyboard time input"
                    },
            ) {
                Icon(
                    imageVector = if (keyboardMode) LClockIcons.ClockRegular else LClockIcons.Keyboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (keyboardMode) {
            var hourText by remember(displayHour) { mutableStateOf("%02d".format(displayHour)) }
            var minuteText by remember(minute) { mutableStateOf("%02d".format(minute)) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        hourText = digits
                        digits.toIntOrNull()?.let { v ->
                            if (is24Hour && v in 0..23) onHour24Change(v)
                            else if (!is24Hour && v in 1..12) {
                                val next = if (isPm) (v % 12) + 12 else v % 12
                                onHour24Change(next)
                            }
                        }
                    },
                    label = { Text("Hour") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                Text(":", style = LClockTypography.DisplayLarge)
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        minuteText = digits
                        digits.toIntOrNull()?.let { v -> if (v in 0..59) onMinuteChange(v) }
                    },
                    label = { Text("Min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                if (!is24Hour) {
                    AmPmSelector(
                        isPm = isPm,
                        onSelectPm = { wantPm ->
                            if (wantPm != isPm) onHour24Change((hour24 + 12) % 24)
                        },
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TimeStepperColumn(
                    value = "%02d".format(displayHour),
                    label = "Hour",
                    onIncrement = { onHour24Change((hour24 + 1) % 24) },
                    onDecrement = { onHour24Change((hour24 + 23) % 24) },
                )
                Text(":", style = LClockTypography.HeroDisplay, color = MaterialTheme.colorScheme.onSurface)
                TimeStepperColumn(
                    value = "%02d".format(minute),
                    label = "Minute",
                    onIncrement = { onMinuteChange((minute + 1) % 60) },
                    onDecrement = { onMinuteChange((minute + 59) % 60) },
                )
                if (!is24Hour) {
                    AmPmSelector(
                        isPm = isPm,
                        onSelectPm = { wantPm ->
                            if (wantPm != isPm) onHour24Change((hour24 + 12) % 24)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    value: String,
    label: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    val shape = RoundedRectangle(LClockRadius.md)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            onClick = onIncrement,
            modifier = Modifier
                .size(48.dp)
                .clip(Capsule())
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .semantics { contentDescription = "Increase $label" },
        ) {
            Icon(LClockIcons.ChevronUp, contentDescription = null, modifier = Modifier.size(20.dp))
        }

        Box(
            modifier = Modifier
                .size(width = 88.dp, height = 76.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value,
                style = LClockTypography.DisplayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }

        IconButton(
            onClick = onDecrement,
            modifier = Modifier
                .size(48.dp)
                .clip(Capsule())
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .semantics { contentDescription = "Decrease $label" },
        ) {
            Icon(LClockIcons.ChevronDown, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun AmPmSelector(
    isPm: Boolean,
    onSelectPm: (Boolean) -> Unit,
) {
    val shape = RoundedRectangle(LClockRadius.md)
    Column(
        modifier = Modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), shape)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(false to "AM", true to "PM").forEach { (pmValue, label) ->
            val selected = isPm == pmValue
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 48.dp)
                    .clip(RoundedRectangle(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    )
                    .clickable { onSelectPm(pmValue) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = LClockTypography.BodyStrong,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
